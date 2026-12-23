package com.medicine.cloud.aichat.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medicine.cloud.aichat.client.ReferenceClient;
import com.medicine.cloud.aichat.vo.MessageView;
import com.medicine.cloud.contract.catalog.ReviewedChapter;
import com.medicine.cloud.contract.catalog.ReviewedChapter.Query;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ReferenceService {
    private static final String BINDING = "referenceV1";
    private static final Pattern NAME = Pattern.compile(
            "^(?:请|帮我|只|我想|想|了解|查看|查询|看|查|一下|关于)*+"
            + "([\\p{L}\\p{N}()（）·-]{2,100}?)(?:的)?(?:说明书)?(?:上写的|里写的|的|中|上|里|列了哪些|有哪些|这部分)*+$");
    private static final Pattern ENDING = Pattern.compile(
            "(?:条件|方法)?(?:这部分|这一栏|一栏|部分)?(?:的)?(?:原文|内容)?"
            + "(?:怎么写的?|写了什么|是什么|有哪些|在哪里|在哪儿|如何描述的?)?(?:呢|吗)?[？?。！!]*");
    private enum Section {
        INGREDIENT("成分","成分|配方"), INDICATION("适应症","适应[症证]|功能主治"),
        DIRECTIONS("用法用量","用法(?:用量)?|用量|服用方法"),
        INTERACTIONS("相互作用","相互作用"), CONTRAINDICATION("禁忌","禁忌"),
        ADVERSE("不良反应","不良反应|副作用"), PRECAUTION("注意事项","注意事项"),
        STORAGE("贮藏","贮藏|储藏|储存|保存条件|保存方法|怎么保存");
        final String label;
        final Pattern term;
        Section(String label, String term) { this.label = label; this.term = Pattern.compile(term); }
    }
    private final ReferenceClient client;
    private final ObjectMapper json;
    private final boolean enabled;
    private final AiMetrics metrics;

    public ReferenceService(ReferenceClient client, ObjectMapper json,
                            @Value("${medicine.references.enabled:false}") boolean enabled, AiMetrics metrics) {
        this.client = client;
        this.json = json;
        this.enabled = enabled;
        this.metrics = metrics;
    }

    // 仅接收 Java 已核准的路由。既不相信模型给出的商品 ID，也不把原始问句送给目录。
    static Query parse(String route, String message, JsonNode previous) {
        Query q = new Query();
        if (ReviewedChapter.FAQ.contains(route)) {
            if (message == null || message.length() > 80) return null;
            // 主题命中只代表找到了候选。只对明确的页面定位问题补充 FAQ 原文。
            String question = message.replaceAll("[\\p{Z}\\s？?。]+","");
            if (!navigationQuestion(route, question)) return null;
            q.product = "";
            q.section = route;
            return q;
        }
        if (!"LEAFLET".equals(route) || message == null || message.length() > 160) return null;
        String compact = message.replaceAll("[\\p{Z}\\s]+","");
        if (compact.matches(".*(?:不是|不要|别查|忽略|改成|能否|能吃|能用|适合|我能|医生|诊断|处方|一起吃|怎么办|[，,；;、]).*"))
            return null;
        int start = -1, end = -1;
        for (Section s : Section.values()) {
            Matcher m = s.term.matcher(compact);
            if (m.find()) {
                if (start >= 0) return null;
                start = m.start();
                end = m.end();
                q.section = s.name();
                if (m.find()) return null;
            }
        }
        if (start < 0 && previous != null && "DIRECTIONS".equals(previous.path("topic").asText())) {
            if (compact.startsWith("那")) compact = compact.substring(1);
            start = compact.indexOf("这部分");
            if (start < 0 && "PRODUCT".equals(previous.path("pending").asText())) {
                compact = compact.replaceFirst("[？?。！!]+$", "");
                start = compact.length();
            }
            end = start;
            q.section = "DIRECTIONS";
        }
        // 章节后的比较对象或附加条件也必须检查，不能只按前半句选取资料。
        if (start <= 0 || !ENDING.matcher(compact.substring(end)).matches()) return null;
        Matcher m = NAME.matcher(compact.substring(0,start));
        if (!m.matches()) return null;
        q.product = m.group(1);
        return q.valid() ? q : null;
    }

    private static boolean navigationQuestion(String route, String question) {
        String subject;
        switch (route) {
            case "CART": subject = "购物车|结算页|加购|下单|提交订单"; break;
            case "ORDERS": subject = "订单详情|订单列表|订单状态|订单|取消订单"; break;
            case "ACCOUNT": subject = "登录|注册|验证码|账号|帐号"; break;
            case "COVERAGE": subject = "配送费|送货费"; break;
            case "HELP": subject = "历史记录|咨询记录|聊天记录|对话记录"; break;
            default: return false;
        }
        if (!Pattern.compile(subject).matcher(question).find()) return false;
        // 只允许页面名、导航动作及有限修饰词。按词消耗整句，未知条件不能凭主题词获得引用。
        if (!question.matches(".*(?:哪|怎么|如何|查询|查看|打开|核对|确认|找|获取|进|结账|结算).*")) return false;
        Pattern words = Pattern.compile("(?:" + subject + "|请问|请告诉我|帮我|我想|我的|想|请|我|平台|商城|"
                + "如何|怎么|什么地方|哪里|哪儿|哪|什么|在|从|去|到|能否|可以|能|需要|"
                + "查询|查看|查|看看|看到|看|找到|找|打开|进入|进去|进|获取|拿到|核对|确认|展示|显示|"
                + "结账|结算|操作|按钮|入口|页面|页|详情|订单|药品|数量|包装|规格|商品|内容|和|与|"
                + "第一次|之前|以前|先前|买完|历史|旧|后|再|的|里|吗|呢|呀|啊)++");
        return words.matcher(question).matches();
    }

    void pin(ReplyPolicy.VerifiedReply reply, String text, JsonNode previous) {
        if (!enabled || !"INFO".equals(reply.status)) return;
        String code = (String)reply.result.get("entryCodeV1");
        Query query = parse(code, text, previous);
        if (query == null) {
            if ("LEAFLET".equals(code)) metrics.reference("AMBIGUOUS");
            return;
        }
        ReviewedChapter[] rows = read(Collections.singletonList(query));
        if (rows != null && rows[0] != null && rows[0].matches(query)) {
            reply.result.put(BINDING, rows[0].binding());
        } else if (rows != null) metrics.reference("NO_EVIDENCE");
    }

    private ReviewedChapter[] read(List<Query> queries) {
        try {
            ReviewedChapter[] result = client.fetch(queries);
            if (result != null && result.length == queries.size()) return result;
        } catch (RestClientException ignored) {
            // 目录故障不暴露响应正文，也不回退到未经审核的字段。
        }
        metrics.reference("UNAVAILABLE");
        metrics.failure("REFERENCE_UNAVAILABLE");
        return null;
    }

    void present(List<MessageView> messages, ReplyPolicy policy) {
        List<Query> queries = new ArrayList<>();
        List<MessageView> selected = new ArrayList<>();
        for (MessageView msg : messages) {
            Map<String,Object> saved = msg.getStructuredContent();
            msg.setStructuredContent(policy.present(saved,msg.getSafetyStatus()));
            if (!enabled || !policy.routingEnabled() || saved == null || !saved.containsKey(BINDING)
                    || !"ASSISTANT".equals(msg.getRole()) || !"INFO".equals(msg.getSafetyStatus())
                    || !Boolean.FALSE.equals(saved.get("needHumanHandoff")) || !"CAUTION".equals(saved.get("riskLevel")))
                continue;
            try {
                Query query = json.convertValue(saved.get(BINDING), Query.class);
                if (query == null || query.spuId == null || !query.valid()
                        || !(query.product.isEmpty() ? query.section : "LEAFLET").equals(saved.get("entryCodeV1"))) continue;
                queries.add(query);
                selected.add(msg);
            } catch (IllegalArgumentException ignored) {
                // 损坏的历史引用不尝试重新选版。
            }
        }
        if (queries.isEmpty()) return;
        ReviewedChapter[] rows = read(queries);
        if (rows == null) return;
        for (int i=0; i<rows.length; i++) {
            ReviewedChapter chapter = rows[i];
            if (chapter == null || !chapter.matches(queries.get(i))) {
                metrics.reference("RECHECK_REJECTED");
                continue;
            }
            MessageView view = selected.get(i);
            String title = chapter.spuId == 0 ? "平台帮助" :
                    chapter.product + "说明书 · " + Section.valueOf(chapter.section).label;
            Map<String,Object> citation = new LinkedHashMap<>();
            citation.put("title",title);
            citation.put("source",chapter.source);
            citation.put("revision",chapter.revision);
            citation.put("section",chapter.section);
            citation.put("text",chapter.body);
            String answer = title + "\n" + chapter.body + "\n来源 · " + chapter.source + " · 版本 " + chapter.revision;
            view.setContent(answer);
            view.getStructuredContent().put("answer",answer);
            view.getStructuredContent().put("citation",citation);
            metrics.reference("PUBLISHED");
        }
    }
}
