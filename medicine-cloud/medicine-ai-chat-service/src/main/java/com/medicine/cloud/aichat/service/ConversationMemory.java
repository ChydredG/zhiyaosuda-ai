package com.medicine.cloud.aichat.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.medicine.cloud.common.exception.BusinessException;
import com.medicine.cloud.contract.catalog.AiCandidateBatch.Check;

import java.io.IOException;
import java.text.Normalizer;
import java.util.*;
import java.util.regex.Pattern;

/** 仅处理当前已校验归属的会话。没有跨会话缓存，也不保存个人或订单字段。 */
final class ConversationMemory {
    private static final Pattern RESET = Pattern.compile(
            "换(?:一?个)?人|换(?:个)?对象|另一个人|别人|其他人|重新问|(?<!是)不是|说错|搞错|记错|纠正|更正|改为|改成|"
            + "(?:给|帮|替|为|轮到|改问|换成|这次是|现在是)我?(?:他|她|家人|朋友|爸|妈|父亲|母亲|孩子|小孩|老人)|"
            + "(?:轮到|改问|换成|这次是|现在是)我");
    private static final Pattern PROXY = Pattern.compile("这[个款种两]|那[个款种两]|它|上次|之前|前面|刚才");
    private static final Set<String> SCOPES = new HashSet<>(Arrays.asList(
            "CATALOG/NONE", "CATALOG/PRODUCT", "CATALOG/SPEC", "FIT/PRODUCT", "FIT/SUBJECT",
            "REFUND/NONE", "REFUND/REFUND", "TRACK/ORDER", "DIRECTIONS/NONE", "DIRECTIONS/PRODUCT"));
    private final ObjectMapper json;

    ConversationMemory(ObjectMapper json) {
        this.json = json;
    }

    private static boolean reset(String message) {
        String text = Normalizer.normalize(message, Normalizer.Form.NFKC).replaceAll("[^\\p{L}\\p{N}]", "");
        return RESET.matcher(text).find();
    }

    ObjectNode prepare(String stored, int version, String message) {
        if (stored != null && !reset(message)) {
            try {
                JsonNode node = json.readTree(stored);
                if (valid(node, true) && node.path("sourceRound").asInt() <= version) {
                    return (ObjectNode) node;
                }
            } catch (IOException ignored) {
                // 未知版本、越界或损坏快照均视为无上文，不记录原值。
            }
        }
        ObjectNode empty = json.createObjectNode().put("version", 1).put("sourceRound", 0)
                .put("topic", "EMPTY").put("pending", "NONE");
        empty.putArray("products");
        return empty;
    }

    private static boolean positiveId(JsonNode id) {
        return id.isIntegralNumber() && id.canConvertToLong() && id.longValue() > 0;
    }

    private static boolean valid(JsonNode state, boolean stored) {
        if (state == null || !state.isObject() || state.size() != (stored ? 5 : 4)
                || !positiveId(state.path("version")) || state.get("version").longValue() != 1
                || !state.path("topic").isTextual() || !state.path("pending").isTextual()) return false;
        if (stored && (!positiveId(state.path("sourceRound")) || !state.get("sourceRound").canConvertToInt()))
            return false;
        String scope = state.get("topic").textValue() + "/" + state.get("pending").textValue();
        JsonNode products = state.path("products");
        if (!SCOPES.contains(scope) || !products.isArray() || products.size() > 3
                || (products.size() > 0) != "CATALOG/NONE".equals(scope)) return false;
        Set<Long> skus = new HashSet<>();
        for (JsonNode item : products) {
            if (!item.isObject() || item.size() != (stored ? 3 : 2)
                    || !positiveId(item.path("spuId")) || !positiveId(item.path("skuId"))
                    || !skus.add(item.get("skuId").longValue())) return false;
            if (stored) {
                String name = item.path("name").textValue();
                if (name == null || name.trim().isEmpty() || name.length() > 100) return false;
            }
        }
        return true;
    }

    // UPDATE 只能与本轮已经通过 ReplyPolicy 的卡片或追问、入口一致。
    String accept(Map<String, Object> upstream, ReplyPolicy.VerifiedReply reply,
                  ObjectNode previous, String message, int round) {
        if (previous == null || !"deepseek".equals(reply.mode)
                || !Arrays.asList("VERIFIED", "ASK", "INFO").contains(reply.status)) return null;
        if ("VERIFIED".equals(reply.status) && PROXY.matcher(message).find()
                && !message.matches("(?s)^不是(?:它|这款|那个|商品|药品).*?[,，。].*(?:商品|药品).+")) {
            Set<Long> eligible = new HashSet<>();
            for (JsonNode item : previous.path("products")) eligible.add(item.path("spuId").longValue());
            for (Check fact : reply.verifiedProducts) {
                if (eligible.size() != 1 || !eligible.contains(fact.spuId)) throw invalid();
            }
        }
        if (!upstream.containsKey("stateUpdate")) return null;
        JsonNode update = json.valueToTree(upstream.get("stateUpdate"));
        if (!valid(update, false)) throw invalid();
        String topic = update.get("topic").textValue();
        String pending = update.get("pending").textValue();
        if (!compatible(reply, topic, pending)) throw invalid();
        if ("SUPPORT".equals(reply.result.get("entryCodeV1"))
                && !"REFUND".equals(json.valueToTree(upstream.get("routing")).path("topic").asText())) throw invalid();
        ObjectNode next = json.createObjectNode().put("version", 1).put("topic", topic)
                .put("pending", pending).put("sourceRound", round);
        next.putArray("products");
        if (reply.verifiedProducts.size() != update.get("products").size()) throw invalid();
        for (int i = 0; i < reply.verifiedProducts.size(); i++) {
            Check fact = reply.verifiedProducts.get(i);
            JsonNode item = update.get("products").get(i);
            if (fact.spuId != item.get("spuId").longValue() || fact.skuId != item.get("skuId").longValue())
                throw invalid();
            next.withArray("products").addObject().put("spuId", fact.spuId).put("skuId", fact.skuId)
                    .put("name", fact.name.trim());
        }
        return next.toString();
    }

    private static boolean compatible(ReplyPolicy.VerifiedReply reply, String topic, String pending) {
        if ("VERIFIED".equals(reply.status)) return "CATALOG".equals(topic) && "NONE".equals(pending);
        String code = (String) reply.result.get("entryCodeV1");
        if (code == null) return false;
        switch (code) {
            case "ASK_CHOICE": return "CATALOG".equals(topic) && "PRODUCT".equals(pending);
            case "ASK_PRODUCT": return "PRODUCT".equals(pending);
            case "ASK_SPEC": case "ASK_SUBJECT": case "ASK_ORDER": case "ASK_REFUND":
                return code.equals("ASK_" + pending);
            case "ORDERS": case "SUPPORT": return "REFUND".equals(topic) && "NONE".equals(pending);
            case "LEAFLET": return "DIRECTIONS".equals(topic) && "NONE".equals(pending);
            default: return false;
        }
    }

    private static BusinessException invalid() {
        return new BusinessException("AGENT_RESPONSE_INVALID", "会话信息不一致，请重新确认查询对象");
    }
}
