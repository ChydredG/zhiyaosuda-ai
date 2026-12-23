package com.medicine.cloud.aichat.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medicine.cloud.aichat.client.CandidateVerifier;
import com.medicine.cloud.common.exception.BusinessException;
import com.medicine.cloud.contract.catalog.AiCandidateBatch;
import com.medicine.cloud.contract.catalog.AiCandidateBatch.Check;
import com.medicine.cloud.contract.catalog.AiCandidateBatch.Status;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.*;

/** 仅允许代码模板与目录事实进入公开消息。同步、SSE 共用。 */
@Component
public class ReplyPolicy {
    private static final Set<String> PRODUCT = new HashSet<>(Arrays.asList(
            "DRUG_SEARCH", "DRUG_DETAIL", "SPECIFICATION_COMPARE"));
    private final CandidateVerifier verifier;
    private final ObjectMapper json;
    private final ServiceEntries entries;

    public ReplyPolicy(CandidateVerifier verifier, ObjectMapper json) {
        this(verifier, json, new ServiceEntries(false, "", "", ""));
    }

    @Autowired
    public ReplyPolicy(CandidateVerifier verifier, ObjectMapper json, ServiceEntries entries) {
        this.verifier = verifier;
        this.json = json;
        this.entries = entries;
    }

    Map<String, Object> present(Map<String, Object> saved, String status) {
        return entries.present(saved, status);
    }

    boolean routingEnabled() {
        return entries.enabled();
    }

    static final String URGENT_TEXT = "当前咨询已暂停商品展示，请及时联系专业医疗人员。如情况紧急，请联系当地急救服务。";

    // 与 Python precheck 同步。仅用于接待期间的独立拦截，不做诊断。
    static boolean urgent(String text) {
        if (text == null) return false;
        String normalized = java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFKC)
                .replaceAll("[^\\p{L}\\p{N}]", "");
        for (String term : Arrays.asList("胸痛", "呼吸困难", "喘不上气", "意识不清", "昏迷", "严重过敏"))
            if (normalized.contains(term)) return true;
        return false;
    }

    static VerifiedReply urgentReply() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("intent", "OTC_CONSULTATION");
        out.put("riskLevel", "EMERGENCY");
        out.put("promptVersion", "reception-precheck-v1");
        out.put("needHumanHandoff", true);
        out.put("missingQuestions", Collections.emptyList());
        out.put("recommendations", Collections.emptyList());
        out.put("disclaimer", "AI 内容仅供 OTC 药品信息参考，不替代医生或药师意见。");
        return finish(out, "policy", "BLOCKED", "咨询提示", URGENT_TEXT, Refusal.SAFETY_POLICY);
    }

    // 仅在整轮成功提交后计数。内部原因码不进入回复或历史。
    enum Refusal {
        SAFETY_POLICY, CONSULTATION, UNVERIFIED_SKU, OUT_OF_STOCK, NOT_ELIGIBLE,
        CATALOG_UNAVAILABLE, ROUTE_UNAVAILABLE, ROUTING_DISABLED
    }

    static final class VerifiedReply {
        final String status;
        final String mode;
        final Map<String, Object> result;
        final List<Check> verifiedProducts;
        final Refusal refusal;

        private VerifiedReply(String status, String mode, Map<String, Object> result, List<Check> facts, Refusal refusal) {
            this.status = status;
            this.mode = mode;
            this.result = result;
            this.verifiedProducts = facts;
            this.refusal = refusal;
        }
    }

    VerifiedReply verify(Map<String, Object> response, String requestId, long conversationId) {
        return verify(response, requestId, conversationId, true);
    }

    VerifiedReply verify(Map<String, Object> response, String requestId, long conversationId, boolean catalogAllowed) {
        JsonNode root = json.valueToTree(response);
        require(requestId.equals(root.path("requestId").textValue())
                && id(root.path("conversationId")) == conversationId);
        String mode = field(root, "mode", 16);
        String decision = field(root, "decision", 16);
        require(Arrays.asList("mock", "deepseek").contains(mode));
        require(Arrays.asList("ALLOW", "HANDOFF", "ASK", "NO_MATCH", "UNAVAILABLE", "INFO", "MOCK").contains(decision));
        JsonNode draft = root.path("result");
        String risk = field(draft, "riskLevel", 16);
        String intent = field(draft, "intent", 32);
        require(Arrays.asList("SELF_CARE", "CAUTION", "HIGH", "EMERGENCY").contains(risk));
        require(PRODUCT.contains(intent) || Arrays.asList("OTC_CONSULTATION", "ORDER_OR_CART_HELP", "OUT_OF_SCOPE").contains(intent));
        field(draft, "answer", 2000);
        field(draft, "conversationTitle", 50);
        field(draft, "disclaimer", 200);
        String version = field(draft, "promptVersion", 100);
        require(draft.path("needHumanHandoff").isBoolean());
        JsonNode items = draft.path("recommendations");
        require(items.isArray() && items.size() <= 3);
        JsonNode missing = draft.path("missingQuestions");
        validateStrings(missing);
        List<AiCandidateBatch.Item> ids = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        for (JsonNode item : items) {
            field(item, "reason", 300);
            validateStrings(item.path("warnings"));
            long spuId = id(item.path("spuId"));
            if (!item.path("skuId").isNull() && item.has("skuId")) {
                long skuId = id(item.path("skuId"));
                require(seen.add(skuId));
                ids.add(new AiCandidateBatch.Item(spuId, skuId));
            }
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("intent", intent);
        out.put("riskLevel", risk);
        out.put("promptVersion", version);
        out.put("needHumanHandoff", false);
        out.put("missingQuestions", Collections.emptyList());
        out.put("recommendations", Collections.emptyList());
        out.put("disclaimer", "AI 内容仅供 OTC 药品信息参考，不替代医生或药师意见。");

        if ("HIGH".equals(risk) || "EMERGENCY".equals(risk) || draft.path("needHumanHandoff").booleanValue()
                || "HANDOFF".equals(decision)) {
            out.put("needHumanHandoff", true);
            return finish(out, mode, "BLOCKED", "咨询提示", URGENT_TEXT, Refusal.SAFETY_POLICY);
        }
        if (root.hasNonNull("routing")) {
            require("deepseek".equals(mode) && "CAUTION".equals(risk) && items.size() == 0);
            return routed(root.get("routing"), out, mode, decision, intent, missing.size());
        }
        if (missing.size() > 0 || "ASK".equals(decision)) {
            out.put("missingQuestions", Collections.singletonList("请补充咨询对象和需要了解的药品名称或规格。"));
            return finish(out, mode, "ASK", "补充咨询信息", "需要补充信息后才能继续。");
        }
        if ("mock".equals(mode)) {
            require("MOCK".equals(decision));
            return finish(out, mode, "MOCK", "模拟咨询", "当前为模拟模式，不调用真实模型或展示商品。");
        }
        if ("ORDER_OR_CART_HELP".equals(intent)) {
            return finish(out, mode, "INFO", "订单与购物车", "请在购物车或我的订单中查看并自行确认操作。");
        }
        if ("OUT_OF_SCOPE".equals(intent)) {
            return finish(out, mode, "INFO", "服务范围", "我可以帮助查询平台非处方药的商品信息和规格。");
        }
        if (!PRODUCT.contains(intent) || !"SELF_CARE".equals(risk)) {
            out.put("needHumanHandoff", true);
            return finish(out, mode, "BLOCKED", "咨询提示", "平台仅提供商品信息，个体用药问题请咨询医生或药师。",
                    Refusal.CONSULTATION);
        }
        if ("UNAVAILABLE".equals(decision)) return unavailable(out, mode);
        if (!"ALLOW".equals(decision) || ids.isEmpty() || ids.size() != items.size()) {
            return finish(out, mode, "NO_MATCH", "药品信息查询", "未能核实具体商品规格，请补充商品名称或重新查询。",
                    Refusal.UNVERIFIED_SKU);
        }

        require(catalogAllowed);
        List<Check> facts = verifier.verify(ids);
        if (facts == null || facts.size() != ids.size()) return unavailable(out, mode);
        List<Map<String, Object>> cards = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (int i = 0; i < facts.size(); i++) {
            Check fact = facts.get(i);
            AiCandidateBatch.Item item = ids.get(i);
            if (fact == null || fact.status == null || fact.status == Status.INVENTORY_UNAVAILABLE
                    || !item.spuId.equals(fact.spuId) || !item.skuId.equals(fact.skuId)) {
                return unavailable(out, mode);
            }
            if (fact.status != Status.OK) {
                return finish(out, mode, "NO_MATCH", "药品信息查询", fact.status == Status.OUT_OF_STOCK
                        ? "所查规格库存不足，请重新查询。" : "所查商品或规格已失效，请重新查询。",
                        fact.status == Status.OUT_OF_STOCK ? Refusal.OUT_OF_STOCK : Refusal.NOT_ELIGIBLE);
            }
            if (fact.name == null || fact.name.trim().isEmpty() || fact.name.length() > 100
                    || fact.specification == null || fact.specification.trim().isEmpty()
                    || fact.specification.length() > 200) return unavailable(out, mode);
            labels.add(fact.name.trim() + "（" + fact.specification.trim() + "）");
            Map<String, Object> card = new LinkedHashMap<>();
            card.put("spuId", fact.spuId);
            card.put("skuId", fact.skuId);
            card.put("reason", "本轮已核对的在售规格");
            card.put("warnings", Collections.emptyList());
            cards.add(card);
        }
        out.put("recommendations", cards);
        // 状态只从当前已核对的目录事实构造，不能反向解析展示文案。
        String name = facts.get(0).name.trim();
        String title = facts.size() == 1 && name.length() <= 42 ? name + "规格查询" : "药品规格查询";
        out.put("conversationTitle", title);
        out.put("answer", "本轮查到" + String.join("、", labels) + "。可打开商品卡查看详情，请以当前可售状态为准。");
        return new VerifiedReply("VERIFIED", mode, out, facts, null);
    }

    private VerifiedReply routed(JsonNode hint, Map<String, Object> out, String mode, String decision,
                                 String intent, int questions) {
        require(hint.isObject() && hint.size() == (hint.has("topic") ? 3 : 2)
                && hint.path("version").isIntegralNumber()
                && hint.path("version").canConvertToInt() && hint.path("version").intValue() == 1);
        String code = field(hint, "code", 24);
        String topic = hint.has("topic") ? field(hint, "topic", 20) : "";
        if (!topic.isEmpty()) {
            require("SUPPORT".equals(code) && Arrays.asList("REFUND", "DELAY", "QUALITY", "PAYMENT").contains(topic)
                    || "COMBINATION".equals(topic) && Arrays.asList("CLINICIAN", "PHARMACIST").contains(code));
        }
        boolean ask = code.startsWith("ASK_");
        boolean trade = Arrays.asList("CART", "ORDERS", "SUPPORT", "COVERAGE").contains(code);
        require((trade ? "ORDER_OR_CART_HELP" : "OUT_OF_SCOPE").equals(intent));
        require((ask ? "ASK" : "INFO").equals(decision) && questions == (ask ? 1 : 0));
        String title;
        String text;
        switch (code) {
            case "ASK_ROLE": title = "选择服务"; text = "你想联系平台客服、药师还是医师？"; break;
            case "ASK_PRODUCT": title = "确认商品"; text = "请提供要查询的商品全名或具体规格。"; break;
            case "ASK_CHOICE": title = "选择商品"; text = "上轮有多款商品，你要查其中哪一款？请告诉我商品全名。"; break;
            case "ASK_SUBJECT": title = "确认咨询对象"; text = "这次是为你本人咨询，还是替其他人咨询？"; break;
            case "ASK_SPEC": title = "确认规格"; text = "这款商品有多个规格，请说出商品全名和要查的包装规格。"; break;
            case "ASK_ORDER": title = "确认订单"; text = "你想查哪一笔订单？请在“我的订单”中选择对应订单。"; break;
            case "ASK_REFUND": title = "确认退款"; text = "你想查哪一笔退款？请在“我的订单”中选择对应的退款记录。"; break;
            case "ASK_NEED": title = "确认需求"; text = "你想先查商品、咨询用药，还是处理订单问题？"; break;
            case "SUPPORT": title = "平台客服"; text = "这个问题可以联系平台客服。涉及交易时，请先在“我的订单”中核对相应订单。"; break;
            case "PHARMACIST": title = "药师咨询"; text = "有关个人用药的问题，建议向药师咨询。"; break;
            case "CLINICIAN": title = "医师咨询"; text = "建议向医疗机构的医师咨询，是否接诊由机构确认。"; break;
            case "CART": title = "购物车"; text = "请在购物车中自行核对商品、数量并确认下单。助手未执行加购或付款。"; break;
            case "ORDERS": title = "我的订单"; text = "请在“我的订单”中选择相应订单，查看详情和可用操作。"; break;
            case "LEAFLET": title = "说明书"; text = "暂时无法核实说明书原文，请核对商品详情与随附说明书。"; break;
            case "COVERAGE": title = "配送范围"; text = "当前无法核实具体地址的配送范围。结算页可查看配送费，配送范围请向平台客服确认。"; break;
            case "ACCOUNT": title = "账号帮助"; text = "请在登录页面核对账号信息。请勿在对话中发送密码或验证码。"; break;
            case "HELP": title = "使用帮助"; text = "可在聊天窗口的“会话”中查看历史咨询或新建对话。"; break;
            case "SCOPE": title = "服务范围"; text = "我可以帮你查商品规格、了解订单操作或寻找咨询入口。"; break;
            case "UNAVAILABLE": title = "服务提示"; text = "暂时无法确认你的需求，请稍后重试。"; break;
            default: throw new BusinessException("AGENT_RESPONSE_INVALID", "AI 服务返回格式异常，请重新查询");
        }
        if (!entries.enabled() && !ask) {
            return finish(out, mode, "INFO", "服务提示", "当前服务入口未开放，请稍后再试。", Refusal.ROUTING_DISABLED);
        }
        // 只保留已核验的诉求类型，不拼接用户原文或模型文案。
        switch (topic) {
            case "REFUND": title = "退款咨询"; text = "请在“我的订单”中核对退款信息。如需确认到账情况，可以联系平台客服。"; break;
            case "DELAY": title = "配送催单"; text = "如需催送，请联系平台客服并说明对应订单。助手尚未代你催单。"; break;
            case "QUALITY": title = "商品质量反馈"; text = "请联系平台客服反馈商品质量问题，说明对应订单和具体情况。"; break;
            case "PAYMENT": title = "支付问题"; text = "请在“我的订单”中核对支付状态。扣款或支付异常可联系平台客服。"; break;
            case "COMBINATION":
                title = "联合用药咨询";
                text = "CLINICIAN".equals(code)
                        ? "关于能否同时用药，可以向医疗机构的医师咨询。是否接诊由机构确认。"
                        : "关于能否同时用药，可以向药师咨询。";
                break;
            default: break;
        }
        out.put("entryCodeV1", code);
        if (ask) {
            out.put("missingQuestions", Collections.singletonList(text));
            return finish(out, mode, "ASK", title, "需要你再确认一下。");
        }
        return finish(out, mode, "INFO", title, text, "UNAVAILABLE".equals(code) ? Refusal.ROUTE_UNAVAILABLE : null);
    }

    private static VerifiedReply unavailable(Map<String, Object> out, String mode) {
        return finish(out, mode, "UNAVAILABLE", "药品信息查询", "商品信息服务暂不可用，请稍后重新查询。",
                Refusal.CATALOG_UNAVAILABLE);
    }

    private static VerifiedReply finish(Map<String, Object> out, String mode, String status,
                                        String title, String answer) {
        return finish(out, mode, status, title, answer, null);
    }

    private static VerifiedReply finish(Map<String, Object> out, String mode, String status,
                                        String title, String answer, Refusal refusal) {
        out.put("conversationTitle", title);
        out.put("answer", answer);
        return new VerifiedReply(status, mode, out, Collections.emptyList(), refusal);
    }

    private static void validateStrings(JsonNode array) {
        require(array.isArray() && array.size() <= 5);
        for (JsonNode value : array) require(value.isTextual() && value.textValue().length() <= 2000);
    }

    private static String field(JsonNode node, String name, int max) {
        String value = node.path(name).textValue();
        require(value != null && !value.trim().isEmpty() && value.length() <= max);
        return value;
    }

    private static long id(JsonNode value) {
        require(value.isIntegralNumber() && value.canConvertToLong() && value.longValue() > 0);
        return value.longValue();
    }

    private static void require(boolean ok) {
        if (!ok) throw new BusinessException("AGENT_RESPONSE_INVALID", "AI 服务返回格式异常，请重新查询");
    }
}
