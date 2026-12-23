package com.medicine.cloud.aichat.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import com.medicine.cloud.aichat.client.AgentClient;
import com.medicine.cloud.aichat.entity.AiConversationEntity;
import com.medicine.cloud.aichat.entity.AiMessageEntity;
import com.medicine.cloud.aichat.mapper.AiConversationMapper;
import com.medicine.cloud.aichat.mapper.AiMessageMapper;
import com.medicine.cloud.aichat.vo.ConversationView;
import com.medicine.cloud.aichat.vo.MessagePageView;
import com.medicine.cloud.aichat.vo.MessageView;
import com.medicine.cloud.aichat.vo.PendingTaskView;
import com.medicine.cloud.aichat.vo.SendMessageView;
import com.medicine.cloud.common.api.PageResult;
import com.medicine.cloud.common.exception.BusinessException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;

@Service
public class AiConversationService {
    private static final java.util.regex.Pattern NON_BLANK = java.util.regex.Pattern.compile("(?U)\\S");
    private final AiConversationMapper conversationMapper;
    private final AiMessageMapper messageMapper;
    private final AgentClient agentClient;
    private final AiMessagePersistenceService persistenceService;
    private final ObjectMapper objectMapper;
    private final ReplyPolicy policy;
    private final ConversationMemory memory;
    private final boolean tasksEnabled;
    private ReferenceService references;
    private AiMetrics metrics;

    @Autowired
    void configure(ReferenceService references, AiMetrics metrics) {
        this.references = references;
        this.metrics = metrics;
    }

    public AiConversationService(AiConversationMapper conversationMapper, AiMessageMapper messageMapper,
                                 AgentClient agentClient, AiMessagePersistenceService persistenceService,
                                 ObjectMapper objectMapper, ReplyPolicy policy) {
        this(conversationMapper, messageMapper, agentClient, persistenceService, objectMapper, policy, false);
    }

    public AiConversationService(AiConversationMapper conversationMapper, AiMessageMapper messageMapper,
                                 AgentClient agentClient, AiMessagePersistenceService persistenceService,
                                 ObjectMapper objectMapper, ReplyPolicy policy,
                                 boolean enabled) {
        this(conversationMapper, messageMapper, agentClient, persistenceService, objectMapper, policy, enabled, false);
    }

    @Autowired
    public AiConversationService(AiConversationMapper conversationMapper, AiMessageMapper messageMapper,
                                 AgentClient agentClient, AiMessagePersistenceService persistenceService,
                                 ObjectMapper objectMapper, ReplyPolicy policy,
                                 @Value("${medicine.routing.context-enabled:false}") boolean enabled,
                                 @Value("${medicine.routing.tasks-enabled:false}") boolean tasksEnabled) {
        this.conversationMapper = conversationMapper;
        this.messageMapper = messageMapper;
        this.agentClient = agentClient;
        this.persistenceService = persistenceService;
        this.objectMapper = objectMapper;
        this.policy = policy;
        this.memory = enabled && policy.routingEnabled() ? new ConversationMemory(objectMapper) : null;
        this.tasksEnabled = tasksEnabled && policy.routingEnabled();
    }

    public ConversationView create(Long userId, String title) {
        AiConversationEntity conversation = new AiConversationEntity();
        conversation.setConversationNo("AI-" + UUID.randomUUID().toString().replace("-", ""));
        conversation.setUserId(userId);
        conversation.setTitle(title == null || title.trim().isEmpty() ? "新对话" : title.trim());
        conversation.setStatus("ACTIVE");
        conversation.setLastMessageTime(LocalDateTime.now());
        conversationMapper.insert(conversation);
        return conversation(userId, conversation.getId());
    }

    public PageResult<ConversationView> list(Long userId, int current, int size) {
        int pageCurrent = Math.max(current, 1);
        int pageSize = Math.min(Math.max(size, 1), 100);
        List<ConversationView> records = new ArrayList<ConversationView>();
        for (AiConversationEntity entity : conversationMapper.selectPage(
                userId, (pageCurrent - 1) * pageSize, pageSize)) {
            records.add(toView(entity));
        }
        return new PageResult<ConversationView>(pageCurrent, pageSize,
                conversationMapper.countByUserId(userId), records);
    }

    public ConversationView conversation(Long userId, Long conversationId) {
        return toView(ownedConversation(userId, conversationId));
    }

    public MessagePageView messages(Long userId, Long conversationId, Long beforeId, int size) {
        AiConversationEntity conversation = ownedConversation(userId, conversationId);
        int limit = Math.min(Math.max(size, 1), 100);
        List<AiMessageEntity> rows = messageMapper.selectPage(conversationId, beforeId, limit + 1);
        boolean hasMore = rows.size() > limit;
        if (hasMore) rows.remove(rows.size() - 1);
        Collections.reverse(rows);
        List<MessageView> records = new ArrayList<MessageView>();
        for (AiMessageEntity row : rows) records.add(toView(row));
        present(records);
        MessagePageView page = new MessagePageView();
        page.setRecords(records);
        page.setPendingTasks(tasks(conversation).views());
        page.setHasMore(hasMore);
        page.setNextBeforeId(hasMore && !rows.isEmpty() ? rows.get(0).getId() : null);
        return page;
    }

    public SendMessageView send(Long userId, Long conversationId, String requestId, String content) {
        return send(userId, conversationId, requestId, content, null);
    }

    public SendMessageView send(Long userId, Long conversationId, String requestId, String content, String taskId) {
        return execute(userId, conversationId, requestId, content, taskId, null);
    }

    public void stream(Long userId, Long conversationId, String requestId, String content,
                       BiConsumer<String, Object> sink) {
        stream(userId, conversationId, requestId, content, null, sink);
    }

    public void stream(Long userId, Long conversationId, String requestId, String content, String taskId,
                       BiConsumer<String, Object> sink) {
        SendMessageView result = execute(userId, conversationId, requestId, content, taskId, sink);
        sink.accept("result", result);
        sink.accept("done", identifiers(requestId, conversationId));
    }

    private static Map<String, Object> identifiers(String requestId, Long conversationId) {
        Map<String, Object> ids = new LinkedHashMap<>();
        ids.put("requestId", requestId);
        ids.put("conversationId", conversationId);
        return ids;
    }

    private SendMessageView execute(Long userId, Long conversationId, String requestId, String content,
                                    String taskId, BiConsumer<String, Object> sink) {
        long started = System.nanoTime();
        try {
            SendMessageView result = runRound(userId, conversationId, requestId, content, taskId, sink);
            if (metrics != null) metrics.body(started, sink != null);
            return result;
        } catch (BusinessException failure) {
            if (metrics != null) metrics.failure(failure.getErrorCode());
            throw failure;
        } catch (RuntimeException failure) {
            if (metrics != null) metrics.failure("INTERNAL");
            throw failure;
        }
    }

    private SendMessageView runRound(Long userId, Long conversationId, String requestId, String content,
                                     String taskId, BiConsumer<String, Object> sink) {
        PreparedRound round = prepare(userId, conversationId, requestId, content, taskId);
        if (round.existingResponse != null) {
            if (metrics != null) metrics.retry("ROUND_REPLAY");
            if (sink != null) sink.accept("start", identifiers(requestId, conversationId));
            return round.existingResponse;
        }

        String reception = round.conversation.getReceptionState();
        if (reception != null) {
            // 排队、接单及等待恢复期间，紧急提示在本地事务内完成，不依赖接待方和模型。
            if (round.urgent) {
                if (sink != null) sink.accept("start", identifiers(requestId, conversationId));
                MessageView warning = persistenceService.saveUrgent(conversationId, userId, requestId, round.content, taskId);
                if (metrics != null) metrics.round("BLOCKED", null, ReplyPolicy.Refusal.SAFETY_POLICY);
                SendMessageView response = new SendMessageView();
                response.setRequestId(requestId);
                response.setConversationId(conversationId);
                response.setConversationTitle("新对话".equals(round.conversation.getTitle()) ? "咨询提示" : round.conversation.getTitle());
                response.setAssistantMessage(warning);
                response.setPendingTasks(java.util.Collections.emptyList());
                return response;
            }
            if (!"QUEUING".equals(reception))
                throw new BusinessException("AI_PAUSED", "AI 已暂停，请在人工接待结束后选择继续 AI 对话");
        }
        // prepare 读取历史之后的任何成功提交都会推进版本，过期快照不能取得执行权。
        int version = round.conversation.getVersion();
        String executionId = UUID.randomUUID().toString().replace("-", "");
        if (conversationMapper.claim(conversationId, userId, version, requestId, executionId) != 1) {
            throw new BusinessException("CONVERSATION_BUSY", "本会话有消息正在处理，请稍后重试");
        }
        boolean committed = false;
        try {
            round.agentRequest.put("executionId", executionId);
            if (sink != null) {
                Map<String, Object> start = identifiers(requestId, conversationId);
                start.put("executionVersion", version + 1);
                sink.accept("start", start);
            }
            Map<String, Object> raw = sink == null ? agentClient.run(round.agentRequest)
                    : streamDraft(round.agentRequest, sink);
            ReplyPolicy.VerifiedReply reply = policy.verify(raw, requestId, conversationId, taskId == null);
            String context = memory == null ? null : memory.accept(raw, reply,
                    (ObjectNode) round.agentRequest.get("conversationState"), round.content, version + 1);
            // 自动会话标题可能跨多个咨询对象持续展示，只留中性主题。卡片仍展示本轮名称。
            if (memory != null && "VERIFIED".equals(reply.status)) {
                reply.result.put("conversationTitle", "药品规格查询");
            }
            PendingTasks tasks = tasks(round.conversation);
            if (tasksEnabled) tasks.afterReply(objectMapper, raw, reply, taskId);
            if (references != null) references.pin(reply, round.content,
                    (ObjectNode)round.agentRequest.get("conversationState"));
            MessageView assistant = persistenceService.saveRound(conversationId, userId, version + 1,
                    requestId, round.content, reply, context, tasks.encode(objectMapper), taskId);
            committed = true;
            if (metrics != null) metrics.round(reply.status, reply.result.get("entryCodeV1"), reply.refusal);
            present(Collections.singletonList(assistant));
            SendMessageView response = new SendMessageView();
            response.setRequestId(requestId);
            response.setConversationId(conversationId);
            response.setConversationTitle("新对话".equals(round.conversation.getTitle())
                    ? (String) reply.result.get("conversationTitle") : round.conversation.getTitle());
            response.setAssistantMessage(assistant);
            response.setPendingTasks(tasks.views());
            return response;
        } catch (BusinessException ex) {
            if (!committed && conversationMapper.cancelledVersion(conversationId, requestId) != null) throw cancelled();
            throw ex;
        } finally {
            if (!committed) conversationMapper.release(conversationId, version + 1);
        }
    }

    private Map<String, Object> streamDraft(Map<String, Object> request, BiConsumer<String, Object> sink) {
        AtomicReference<Map<String, Object>> result = new AtomicReference<>();
        agentClient.stream(request, (event, data) -> {
            if ("result".equals(event)) {
                if (data == null || !result.compareAndSet(null, data)) throw invalidStream();
            } else if ("phase".equals(event)) {
                boolean checking = "VERIFYING".equals(data.get("code"));
                Map<String, String> phase = new LinkedHashMap<>();
                phase.put("code", checking ? "VERIFYING" : "ANALYZING");
                phase.put("message", checking ? "正在核对回复…" : "正在分析咨询内容…");
                sink.accept("phase", phase);
            } else if ("error".equals(event)) {
                throw invalidStream();
            }
            // delta、replace 和其他上游内容均不进入公开流。
        });
        if (result.get() == null) throw invalidStream();
        return result.get();
    }

    private static BusinessException invalidStream() {
        return new BusinessException("AGENT_RESPONSE_INVALID", "AI 服务未返回有效结果");
    }

    private PreparedRound prepare(Long userId, Long conversationId, String requestId, String content, String taskId) {
        if (conversationId == null || conversationId <= 0) {
            throw new BusinessException("CONVERSATION_NOT_FOUND", "会话不存在");
        }
        if (requestId == null || !NON_BLANK.matcher(requestId).find() || requestId.codePointCount(0, requestId.length()) > 64) {
            throw new BusinessException("AI_REQUEST_ID_INVALID", "requestId 不能为空且不能超过 64 个字符");
        }
        if (taskId != null && content != null) {
            throw new BusinessException("AI_MESSAGE_INVALID", "继续事项不能附带其他消息");
        }
        if (taskId == null && (content == null || !NON_BLANK.matcher(content).find() || content.codePointCount(0, content.length()) > 2000)) {
            throw new BusinessException("AI_MESSAGE_INVALID", "消息不能为空且不能超过 2000 个字符");
        }
        if (content != null) content = content.trim();
        AiConversationEntity conversation = ownedConversation(userId, conversationId);
        if (!"ACTIVE".equals(conversation.getStatus())) {
            throw new BusinessException("CONVERSATION_CLOSED", "会话已关闭");
        }
        if (conversationMapper.cancelledVersion(conversationId, requestId) != null) throw cancelled();
        List<AiMessageEntity> old = messageMapper.selectRound(conversationId, requestId);
        if (!old.isEmpty()) {
            if (!java.util.Objects.equals(taskId, old.get(0).getSourceTaskId())
                    || (taskId == null && !content.equals(old.get(0).getContent()))) {
                throw new BusinessException("REQUEST_ID_CONFLICT", "相同 requestId 不能提交不同内容");
            }
            if (old.size() == 2 && "USER".equals(old.get(0).getRole()) && "ASSISTANT".equals(old.get(1).getRole())) {
                return new PreparedRound(content, conversation, null,
                        response(old.get(1), requestId, conversation));
            }
            throw invalidStream();
        }

        if (taskId != null) content = tasks(conversation).question(taskId);
        List<AiMessageEntity> history = messageMapper.selectRecent(conversationId, 20);
        List<Map<String, Object>> recent = new ArrayList<Map<String, Object>>();
        for (int i = history.size() - 1; i >= 0; i--) {
            if (legacy(history.get(i))) continue;
            // V1 只保留风险预检需要的用户文本。Python 在调用模型前剥离整个历史。
            if ((memory != null || tasksEnabled) && !"USER".equals(history.get(i).getRole())) continue;
            Map<String, Object> item = new LinkedHashMap<String, Object>();
            item.put("role", history.get(i).getRole().toLowerCase(Locale.ROOT));
            item.put("content", history.get(i).getContent());
            recent.add(item);
        }
        Map<String, Object> request = new LinkedHashMap<String, Object>();
        request.put("requestId", requestId);
        request.put("conversationId", conversationId);
        request.put("message", content);
        request.put("recentMessages", recent);
        if (tasksEnabled) request.put("taskMode", taskId == null ? "DETECT" : "RESUME");
        if (memory != null) {
            request.put("conversationState", memory.prepare(taskId == null ? conversation.getContextJson() : null,
                    conversation.getVersion(), content));
        }
        PreparedRound prepared = new PreparedRound(content, conversation, request, null);
        if (conversation.getReceptionState() != null) {
            prepared.urgent = ReplyPolicy.urgent(content) || recent.stream()
                    .anyMatch(m -> "user".equals(m.get("role")) && ReplyPolicy.urgent((String) m.get("content")));
        }
        return prepared;
    }

    private static class PreparedRound {
        private boolean urgent;
        private final String content;
        private final AiConversationEntity conversation;
        private final Map<String, Object> agentRequest;
        private final SendMessageView existingResponse;

        PreparedRound(String content, AiConversationEntity conversation,
                      Map<String, Object> agentRequest, SendMessageView existingResponse) {
            this.content = content;
            this.conversation = conversation;
            this.agentRequest = agentRequest;
            this.existingResponse = existingResponse;
        }
    }

    private PendingTasks tasks(AiConversationEntity conversation) {
        return PendingTasks.load(objectMapper, tasksEnabled ? conversation.getPendingTasks() : null);
    }

    public List<PendingTaskView> dismiss(Long userId, Long id, String taskId) {
        AiConversationEntity conversation = ownedConversation(userId, id);
        PendingTasks tasks = tasks(conversation);
        tasks.question(taskId);
        tasks.remove(taskId);
        if (conversationMapper.dismiss(id, userId, conversation.getVersion(), tasks.encode(objectMapper)) != 1) {
            throw new BusinessException("CONVERSATION_BUSY", "会话状态已改变，请刷新后重试");
        }
        return tasks.views();
    }

    public Map<String, String> cancel(Long userId, Long id, String requestId, Integer version) {
        AiConversationEntity current = ownedConversation(userId, id);
        if (requestId == null || version == null || version <= 0 || !"ACTIVE".equals(current.getStatus())) {
            throw new BusinessException("ROUND_EXPIRED", "执行版本无效或会话已关闭");
        }
        String key = current.getExecutionId();
        if (version.equals(current.getVersion()) && requestId.equals(current.getActiveRequestId()) && key != null
                && persistenceService.cancel(id, userId, version, requestId, key)) {
            // 事务已结束。即使上游断线或晚到，旧版本也无法写入或发布。
            agentClient.cancel(key);
            return Collections.singletonMap("status", "CANCELLED");
        }
        if (version.equals(conversationMapper.cancelledVersion(id, requestId)))
            return Collections.singletonMap("status", "CANCELLED");
        if (messageMapper.selectRound(id, requestId).size() == 2)
            return Collections.singletonMap("status", "COMMITTED");
        return Collections.singletonMap("status", "STALE");
    }

    private static BusinessException cancelled() {
        return new BusinessException("ROUND_CANCELLED", "本次请求已取消");
    }

    public void close(Long userId, Long id) {
        ownedConversation(userId, id);
        if (conversationMapper.updateStatus(userId, id, "CLOSED") != 1)
            throw new BusinessException("RECEPTION_ACTIVE", "请先结束或取消人工接待");
    }

    public void delete(Long userId, Long id) {
        ownedConversation(userId, id);
        if (conversationMapper.softDeleteOwned(userId, id) != 1)
            throw new BusinessException("RECEPTION_ACTIVE", "请先结束或取消人工接待");
    }

    public long conversationCount() {
        return conversationMapper.countActiveRecords();
    }

    private AiConversationEntity ownedConversation(Long userId, Long conversationId) {
        AiConversationEntity conversation = conversationMapper.selectOwned(userId, conversationId);
        if (conversation == null) throw new BusinessException("CONVERSATION_NOT_FOUND", "会话不存在");
        return conversation;
    }

    private SendMessageView response(AiMessageEntity assistant, String requestId,
                                     AiConversationEntity conversation) {
        SendMessageView result = new SendMessageView();
        result.setRequestId(requestId);
        result.setConversationId(conversation.getId());
        result.setConversationTitle(conversation.getTitle());
        result.setAssistantMessage(toView(assistant));
        present(Collections.singletonList(result.getAssistantMessage()));
        result.setPendingTasks(tasks(conversation).views());
        return result;
    }

    private ConversationView toView(AiConversationEntity entity) {
        ConversationView view = new ConversationView();
        view.setId(entity.getId());
        view.setConversationNo(entity.getConversationNo());
        view.setUserId(entity.getUserId());
        view.setTitle(entity.getTitle());
        view.setStatus(entity.getStatus());
        view.setRiskLevel(entity.getRiskLevel());
        view.setModelName(entity.getModelName());
        view.setLastMessageTime(entity.getLastMessageTime());
        view.setCreateTime(entity.getCreateTime());
        view.setUpdateTime(entity.getUpdateTime());
        return view;
    }

    private void present(List<MessageView> messages) {
        if (references != null) references.present(messages, policy);
        else for (MessageView msg : messages)
            msg.setStructuredContent(policy.present(msg.getStructuredContent(), msg.getSafetyStatus()));
    }

    private MessageView toView(AiMessageEntity entity) {
        MessageView view = new MessageView();
        view.setId(entity.getId());
        view.setConversationId(entity.getConversationId());
        view.setRequestId(entity.getRequestId());
        view.setRole(entity.getRole());
        // 旧版 PASS 从未经过复核，保留原始存储，但不重新公开其草稿和可操作卡片。
        view.setContent(legacy(entity) ? "旧版回答未经复核，请重新查询。" : entity.getContent());
        view.setStructuredContent(legacy(entity) ? null : jsonObject(entity.getStructuredContent()));
        view.setInputTokens(entity.getInputTokens());
        view.setOutputTokens(entity.getOutputTokens());
        view.setLatencyMs(entity.getLatencyMs());
        view.setSafetyStatus(legacy(entity) ? "LEGACY" : entity.getSafetyStatus());
        view.setErrorCode(entity.getErrorCode());
        view.setModelName(entity.getModelName());
        view.setPromptVersion(entity.getPromptVersion());
        view.setCreateTime(entity.getCreateTime());
        return view;
    }

    private Map<String, Object> jsonObject(String value) {
        if (value == null) return null;
        try {
            return objectMapper.readValue(value, new TypeReference<Map<String, Object>>() { });
        } catch (Exception exception) {
            return new LinkedHashMap<String, Object>();
        }
    }

    private boolean legacy(AiMessageEntity row) {
        return "ASSISTANT".equals(row.getRole())
                && (row.getSafetyStatus() == null || "PASS".equals(row.getSafetyStatus()));
    }
}
