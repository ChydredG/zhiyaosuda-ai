package com.medicine.cloud.aichat.service;

import com.medicine.cloud.aichat.client.AgentClient;
import com.medicine.cloud.aichat.dto.ReceptionCommand;
import com.medicine.cloud.aichat.entity.AiConversationEntity;
import com.medicine.cloud.aichat.mapper.AiConversationMapper;
import com.medicine.cloud.common.exception.BusinessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

/** 接待单与会话在同库。所有写入先锁会话，再锁其最新工单，事务外调用远端。 */
@Service
public class ReceptionService {
    private final JdbcTemplate db;
    private final TransactionTemplate tx;
    private final AiConversationMapper conversations;
    private final AiMessagePersistenceService persistence;
    private final AgentClient agent;
    private final ReceptionChannels channels;
    private final TaskExecutor executor;
    @org.springframework.beans.factory.annotation.Autowired
    AiMetrics metrics;

    public void displayed(String target) {
        if (!Arrays.asList("SUPPORT","PHARMACIST","CLINICIAN").contains(target)
                || !(channels.targets.contains(target) || channels.entries.directory().containsKey(target))) throw invalid();
        // 浏览器可见性回报只用于统计，不作为确认、领取或授权依据。
        if (metrics != null) metrics.reception("DISPLAYED", target);
    }
    private static final List<String> SUPPORT = Arrays.asList("订单状态", "退款进度", "配送问题", "支付问题", "商品质量");
    private static final String SELECT = "SELECT id, target, state, owner_id, request_id, summary, "
            + "expires_at<=NOW(3) AS expired FROM ai_reception WHERE conversation_id=? ";

    public ReceptionService(JdbcTemplate db, TransactionTemplate tx, AiConversationMapper conversations,
                            AiMessagePersistenceService persistence, AgentClient agent, ReceptionChannels channels,
                            @Qualifier("aiStreamExecutor") TaskExecutor executor) {
        this.db = db;
        this.tx = tx;
        this.conversations = conversations;
        this.persistence = persistence;
        this.agent = agent;
        this.channels = channels;
        this.executor = executor;
    }

    public Map<String,Object> directory() {
        return view(null);
    }

    public Map<String,Object> user(long user, long conversation, ReceptionCommand cmd) {
        if (cmd != null) validate(cmd);
        return tx.execute(status -> {
            AiConversationEntity session = conversations.lockActive(conversation);
            if (session == null || !session.getUserId().equals(user)) throw denied();
            Ticket ticket = latest(session);
            if (cmd != null) {
                if ("SUBMIT".equals(cmd.action)) {
                    ticket = submit(session, user, ticket, cmd);
                } else {
                    if (ticket == null || !Long.valueOf(ticket.id).equals(cmd.ticketId)) throw changed();
                    if (!replay(ticket, "USER", user, cmd)) {
                        if ("CANCEL".equals(cmd.action) && "QUEUING".equals(ticket.state)) {
                            change(conversation, ticket, "CANCELLED", null);
                        } else if ("END".equals(cmd.action) && "HUMAN_SERVING".equals(ticket.state)) {
                            change(conversation, ticket, "COMPLETED", ticket.owner);
                        } else if ("RESUME".equals(cmd.action) && "COMPLETED".equals(ticket.state)) {
                            change(conversation, ticket, "AI_SERVING", ticket.owner);
                        } else if (!"MESSAGE".equals(cmd.action) || !"HUMAN_SERVING".equals(ticket.state)) {
                            if ("TIMEOUT".equals(ticket.state)) return view(ticket);
                            throw changed();
                        }
                        event(ticket, "USER", user, cmd.requestId, cmd.action, body(cmd));
                    }
                }
            }
            return view(ticket);
        });
    }

    private Ticket submit(AiConversationEntity session, long user, Ticket current, ReceptionCommand cmd) {
        if (!cmd.confirmed || cmd.ticketId != null || !("SUPPORT".equals(cmd.target)
                && "TRADE_HELP".equals(cmd.purpose) || "PHARMACIST".equals(cmd.target)
                && "MEDICATION_HELP".equals(cmd.purpose))) throw invalid();
        String summary = cmd.share ? text(cmd, 240) : "";
        if (cmd.share && "SUPPORT".equals(cmd.target) && !SUPPORT.contains(summary)) throw invalid();
        if (!cmd.share && cmd.text != null && !cmd.text.isEmpty()) throw invalid();
        if (current != null && cmd.requestId.equals(current.key)) {
            if (!current.target.equals(cmd.target) || !current.summary.equals(summary)) throw changed();
            if (metrics != null) metrics.retry("SUBMIT_REPLAY");
            return current;
        }
        long id = session.getId();
        if (current != null && (Arrays.asList("QUEUING","HUMAN_SERVING","COMPLETED").contains(current.state)
                || db.queryForObject("SELECT COUNT(*) FROM ai_reception WHERE conversation_id=? AND request_id=?",
                Integer.class, id, cmd.requestId) > 0)) throw changed();
        if (metrics != null) metrics.reception("CONFIRMED", cmd.target);
        if (!channels.targets.contains(cmd.target)) {
            if (metrics != null) metrics.failure("OFFLINE");
            throw new BusinessException("OFFLINE", "该渠道暂不受理新申请，可查看其他服务入口");
        }
        db.update("INSERT INTO ai_reception(conversation_id,request_id,target,summary,state,expires_at) "
                + "VALUES(?,?,?,?,'QUEUING',DATE_ADD(NOW(3),INTERVAL ? MINUTE))",
                id, cmd.requestId, cmd.target, summary, channels.minutes);
        db.update("UPDATE ai_conversation SET reception_state='QUEUING' WHERE id=?", id);
        Ticket ticket = latest(session);
        event(ticket, "USER", user, cmd.requestId, "SUBMIT", "");
        return ticket;
    }

    public Map<String,Object> desk(long admin) {
        String role = channels.role(admin);
        Map<String,Object> result = new LinkedHashMap<>();
        result.put("target", role);
        result.put("accepting", channels.targets.contains(role));
        // 领取前不暴露摘要、会话、用户身份及消息。
        result.put("tickets", db.queryForList("SELECT id, state, DATE_FORMAT(created_at,'%m-%d %H:%i') AS created "
                + "FROM ai_reception WHERE target=? AND ((state='QUEUING' AND expires_at>NOW(3)) "
                + "OR (state='HUMAN_SERVING' AND owner_id=?)) ORDER BY state,id LIMIT 100", role, admin));
        return result;
    }

    public Map<String,Object> operate(long admin, long ticketId, ReceptionCommand cmd) {
        String role = channels.role(admin);
        if (cmd != null) {
            validate(cmd);
            if (!Long.valueOf(ticketId).equals(cmd.ticketId)) throw changed();
        }
        List<Long> ids = db.queryForList("SELECT conversation_id FROM ai_reception WHERE id=? AND target=?",
                Long.class, ticketId, role);
        if (ids.isEmpty()) throw denied();
        long conversation = ids.get(0);
        AtomicReference<String> stop = new AtomicReference<>();
        Map<String,Object> result = tx.execute(status -> {
            AiConversationEntity session = conversations.lockActive(conversation);
            if (session == null) throw changed();
            Ticket ticket = latest(session);
            if (ticket == null || ticket.id != ticketId || !role.equals(ticket.target)) throw changed();
            if ("TIMEOUT".equals(ticket.state)) return Collections.singletonMap("state","TIMEOUT");
            boolean claim = cmd != null && "CLAIM".equals(cmd.action);
            if (!Long.valueOf(admin).equals(ticket.owner) && !(claim && "QUEUING".equals(ticket.state))) throw denied();
            if (cmd != null && !replay(ticket, "ADMIN", admin, cmd)) {
                if (claim && "QUEUING".equals(ticket.state)) {
                    if (session.getExecutionId() != null) {
                        if (!persistence.cancel(conversation, session.getUserId(), session.getVersion(),
                                session.getActiveRequestId(), session.getExecutionId())) throw changed();
                        stop.set(session.getExecutionId());
                    }
                    change(conversation, ticket, "HUMAN_SERVING", admin);
                } else if ("HUMAN_SERVING".equals(ticket.state) && "END".equals(cmd.action)) {
                    change(conversation, ticket, "COMPLETED", admin);
                } else if (!"HUMAN_SERVING".equals(ticket.state) || !"MESSAGE".equals(cmd.action)) {
                    throw changed();
                }
                event(ticket, "ADMIN", admin, cmd.requestId, cmd.action, body(cmd));
            }
            return detail(ticket, "ADMIN");
        });
        if (stop.get() != null) {
            // 领取已持久化，停止信号不能拖延接待回执，也不能改变本地已取消的结果。
            try {
                executor.execute(() -> agent.cancel(stop.get()));
            } catch (TaskRejectedException saturated) {
                org.slf4j.LoggerFactory.getLogger(ReceptionService.class).warn("Reception stop queue full");
            }
        }
        return result;
    }

    private static final class Ticket {
        long id;
        String target, state, key, summary;
        Long owner;
        boolean expired;
    }

    private Ticket latest(AiConversationEntity session) {
        List<Ticket> rows = db.query(SELECT + "ORDER BY id DESC LIMIT 1 FOR UPDATE", (rs, i) -> {
            Ticket t = new Ticket();
            t.id = rs.getLong("id");
            t.target = rs.getString("target");
            t.state = rs.getString("state");
            t.key = rs.getString("request_id");
            t.summary = rs.getString("summary");
            long owner = rs.getLong("owner_id");
            t.owner = rs.wasNull() ? null : owner;
            t.expired = rs.getBoolean("expired");
            return t;
        }, session.getId());
        if (rows.isEmpty()) return null;
        Ticket ticket = rows.get(0);
        if ("QUEUING".equals(ticket.state) && ticket.expired) {
            change(session.getId(), ticket, "TIMEOUT", null);
            event(ticket, "SYSTEM", 0, "timeout", "TIMEOUT", "");
        }
        return ticket;
    }

    private void change(long conversation, Ticket ticket, String next, Long owner) {
        db.update("UPDATE ai_reception SET state=?, owner_id=? WHERE id=?", next, owner, ticket.id);
        if ("HUMAN_SERVING".equals(next)) {
            // 同时使尚未申请执行权的旧快照失效，清除跨主题绑定。
            db.update("UPDATE ai_conversation SET reception_state=?,version=version+1,context_json=NULL,"
                    + "pending_tasks=NULL WHERE id=?", next, conversation);
        } else {
            db.update("UPDATE ai_conversation SET reception_state=? WHERE id=?",
                    "COMPLETED".equals(next) ? next : null, conversation);
        }
        ticket.state = next;
        ticket.owner = owner;
    }

    private boolean replay(Ticket t, String actor, long id, ReceptionCommand cmd) {
        List<Boolean> matches = db.query("SELECT kind,body FROM ai_reception_event WHERE ticket_id=? "
                + "AND actor=? AND actor_id=? AND request_id=?", (rs,i) -> cmd.action.equals(rs.getString("kind"))
                && body(cmd).equals(rs.getString("body")), t.id, actor, id, cmd.requestId);
        if (matches.isEmpty()) return false;
        if (!matches.get(0)) throw changed();
        if (metrics != null) metrics.retry("EVENT_REPLAY");
        return true;
    }

    private void event(Ticket t, String actor, long id, String key, String kind, String body) {
        db.update("INSERT INTO ai_reception_event(ticket_id,actor,actor_id,request_id,kind,body) VALUES(?,?,?,?,?,?)",
                t.id, actor, id, key, kind, body);
        if (metrics != null) metrics.committed(kind, t.target);
    }

    private Map<String,Object> view(Ticket t) {
        Map<String,Object> out = new LinkedHashMap<>();
        out.put("channels", channels.targets);
        out.put("links", channels.entries.directory());
        out.put("directory", channels.entries.enabled());
        out.put("orderRead", channels.orderRead);
        out.put("topics", SUPPORT);
        if (t != null) {
            Map<String,Object> ticket = detail(t, "USER");
            ticket.put("requestId", t.key);
            out.put("ticket", ticket);
        }
        return out;
    }

    private Map<String,Object> detail(Ticket t, String viewer) {
        Map<String,Object> out = new LinkedHashMap<>();
        out.put("id", t.id);
        out.put("state", t.state);
        out.put("target", t.target);
        if (Arrays.asList("HUMAN_SERVING","QUEUING","COMPLETED").contains(t.state)) {
            out.put("summary", t.summary);
            List<Map<String,Object>> messages = db.queryForList("SELECT id, actor, body, "
                    + "CASE WHEN actor=? THEN request_id END AS requestId "
                    + "FROM ai_reception_event WHERE ticket_id=? AND kind='MESSAGE' ORDER BY id DESC LIMIT 100", viewer, t.id);
            Collections.reverse(messages);
            out.put("messages", messages);
        }
        return out;
    }

    private static void validate(ReceptionCommand cmd) {
        if (cmd.requestId == null || !cmd.requestId.matches("[A-Za-z0-9_-]{1,64}") || cmd.action == null)
            throw invalid();
        if (ReplyPolicy.urgent(cmd.text)) throw new BusinessException("URGENT", ReplyPolicy.URGENT_TEXT);
    }

    private static String text(ReceptionCommand cmd, int max) {
        String text = cmd.text == null ? "" : cmd.text.trim();
        if (text.isEmpty() || text.length() > max || text.matches("(?s).*(?:[0-9][ -]*){7,}.*")
                || text.contains("@") || text.matches("(?s).*(?:收货人|身份证|验证码|电话|住址|地址|密码).*"))
            throw new BusinessException("INVALID_TEXT", "请简要描述问题，勿填写身份、联系方式、地址或支付信息");
        return text;
    }

    private static String body(ReceptionCommand cmd) {
        return "MESSAGE".equals(cmd.action) ? text(cmd,500) : "";
    }

    private static BusinessException invalid() {
        return new BusinessException("INVALID_RECEPTION", "请核对接收方、用途及分享内容后确认");
    }

    private static BusinessException denied() {
        return new BusinessException("RECEPTION_DENIED", "无权访问该接待单");
    }

    private static BusinessException changed() {
        return new BusinessException("RECEPTION_CHANGED", "接待状态已变化，请刷新后确认");
    }
}
