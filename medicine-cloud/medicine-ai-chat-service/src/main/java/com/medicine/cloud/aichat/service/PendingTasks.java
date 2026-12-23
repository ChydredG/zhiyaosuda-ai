package com.medicine.cloud.aichat.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medicine.cloud.aichat.vo.PendingTaskView;
import com.medicine.cloud.common.exception.BusinessException;

import java.io.IOException;
import java.util.*;

/** 只保留不透明引用和任务种类。继续操作生成新的固定问题，不携带上一任务的实体或权限。 */
final class PendingTasks {
    private enum Kind {
        REFUND("退款咨询", "怎么申请退款", "ORDERS"), STOCK("查询库存", "查商品库存", "ASK_PRODUCT"),
        SPEC("查询规格", "查商品规格", "ASK_PRODUCT"), SEARCH("查询商品", "查商品", "ASK_PRODUCT"),
        ORDER("查询订单", "查订单状态", "ASK_ORDER", "ORDERS"), DELIVERY("查询配送", "查物流", "ASK_ORDER", "ORDERS"),
        CART("查看购物车", "查看购物车", "CART"), QUALITY("反馈商品质量", "商品有质量问题", "SUPPORT"),
        PAYMENT("咨询支付问题", "支付异常", "SUPPORT");

        final String label;
        final String question;
        final List<String> permitted;

        Kind(String label, String question, String... permitted) {
            this.label = label;
            this.question = question;
            this.permitted = Arrays.asList(permitted);
        }
    }

    private final Map<String, Kind> entries = new LinkedHashMap<>();

    static PendingTasks load(ObjectMapper json, String stored) {
        PendingTasks tasks = new PendingTasks();
        if (stored == null) return tasks;
        try {
            JsonNode node = json.readTree(stored);
            if (node == null || !node.isObject() || node.size() > 3) return tasks;
            for (Iterator<String> it = node.fieldNames(); it.hasNext();) {
                String key = it.next();
                if (!key.matches("[0-9a-f]{32}")) return new PendingTasks();
                Kind value = Kind.valueOf(node.get(key).asText());
                if (tasks.entries.containsValue(value)) return new PendingTasks();
                tasks.entries.put(key, value);
            }
        } catch (IOException | IllegalArgumentException ignored) {
            return new PendingTasks();
        }
        return tasks;
    }

    String question(String id) {
        Kind kind = entries.get(id);
        if (kind == null) throw new BusinessException("TASK_EXPIRED", "该事项已处理或已失效，请刷新会话");
        return kind.question;
    }

    void remove(String id) {
        entries.remove(id);
    }

    void afterReply(ObjectMapper json, Map<String, Object> raw, ReplyPolicy.VerifiedReply reply, String source) {
        if ("BLOCKED".equals(reply.status)) {
            entries.clear();
            return;
        }
        if (source != null) {
            if (raw.containsKey("deferredTasks")) throw invalid();
            String code = (String) reply.result.get("entryCodeV1");
            if ("UNAVAILABLE".equals(code) || "MOCK".equals(reply.status)) return;
            Kind task = entries.get(source);
            if (task == null || !task.permitted.contains(code)) throw invalid();
            if ("SUPPORT".equals(code) && !task.name().equals(json.valueToTree(raw.get("routing")).path("topic").asText()))
                throw invalid();
            remove(source);
            return;
        }
        if (!raw.containsKey("deferredTasks")) return;
        JsonNode codes = json.valueToTree(raw.get("deferredTasks"));
        if (!"INFO".equals(reply.status) || !"deepseek".equals(reply.mode)
                || !Arrays.asList("SUPPORT", "PHARMACIST", "CLINICIAN", "ORDERS", "CART", "LEAFLET")
                        .contains(reply.result.get("entryCodeV1"))
                || !codes.isArray() || codes.size() == 0 || codes.size() > 3) throw invalid();
        for (JsonNode code : codes) {
            if (!code.isTextual()) throw invalid();
            Kind kind;
            try {
                kind = Kind.valueOf(code.textValue());
            } catch (IllegalArgumentException ignored) {
                throw invalid();
            }
            if (entries.size() < 3 && !entries.containsValue(kind)) {
                entries.put(UUID.randomUUID().toString().replace("-", ""), kind);
            }
        }
    }

    String encode(ObjectMapper json) {
        return entries.isEmpty() ? null : json.valueToTree(entries).toString();
    }

    List<PendingTaskView> views() {
        List<PendingTaskView> views = new ArrayList<>();
        entries.forEach((id, kind) -> views.add(new PendingTaskView(id, kind.label)));
        return views;
    }

    private static BusinessException invalid() {
        return new BusinessException("AGENT_RESPONSE_INVALID", "待处理事项格式异常，请重试");
    }
}
