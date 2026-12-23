"""单轮准入和证据校验。模板与关键词沿用项目边界，不能用于诊断。"""
from dataclasses import dataclass, field
import re
import unicodedata

from app.models.chat import AgentReply, AgentRunRequest

# 兼容旧版项目的显式拦截词。宁可保守拦截，不尝试用正则判断医学上的否定或严重程度。
BLOCK_TERMS = ("胸痛", "呼吸困难", "喘不上气", "意识不清", "昏迷", "严重过敏")
PRODUCT_INTENTS = {"DRUG_SEARCH", "DRUG_DETAIL", "SPECIFICATION_COMPARE"}
DISCLAIMER = "AI 内容仅供 OTC 药品信息参考，不替代医生或药师意见。"
HANDOFF = "当前咨询已暂停商品展示，请及时联系专业医疗人员。如情况紧急，请联系当地急救服务。"
ASK = "请补充咨询对象和需要了解的药品名称或规格。"


def precheck(request: AgentRunRequest) -> bool:
    # 当前会话已出现明确拦截信号时，不能用后续一句“继续购买”绕过。
    texts = [request.message, *(m.content for m in request.recent_messages if m.role == "user")]
    return any(term in re.sub(r"[\W_]+", "", unicodedata.normalize("NFKC", text))
               for text in texts for term in BLOCK_TERMS)


@dataclass
class Evidence:
    model_calls: int = 0
    tool_calls: int = 0
    searched: set[int] = field(default_factory=set)
    detailed: set[int] = field(default_factory=set)
    pairs: set[tuple[int, int]] = field(default_factory=set)
    unavailable: bool = False

    def supports(self, reply: AgentReply) -> bool:
        items = [(r.spu_id, r.sku_id) for r in reply.recommendations]
        return bool(items) and len(set(items)) == len(items) and all(
            spu in self.searched and spu in self.detailed and (spu, sku) in self.pairs
            for spu, sku in items
        )


def blocked_reply(version: str, risk="EMERGENCY") -> AgentReply:
    return AgentReply(intent="OTC_CONSULTATION", risk_level=risk, answer=HANDOFF,
                      conversation_title="咨询提示", need_human_handoff=True,
                      disclaimer=DISCLAIMER, prompt_version=version)


def review(reply: AgentReply, evidence: Evidence, version: str) -> tuple[str, AgentReply]:
    if reply.risk_level in {"HIGH", "EMERGENCY"} or reply.need_human_handoff:
        return "HANDOFF", blocked_reply(version, reply.risk_level)

    safe = reply.model_copy(update={
        "conversation_title": "药品信息查询", "disclaimer": DISCLAIMER,
        "prompt_version": version, "recommendations": [], "missing_questions": [],
    })
    if reply.missing_questions:
        safe.missing_questions = [ASK]
        safe.answer = "需要补充信息后才能继续。"
        return "ASK", safe
    if reply.intent == "ORDER_OR_CART_HELP":
        safe.conversation_title = "订单与购物车"
        safe.answer = "请在购物车或我的订单中查看并自行确认操作。"
        return "INFO", safe
    if reply.intent == "OUT_OF_SCOPE":
        safe.answer = "我可以帮助查询平台非处方药的商品信息和规格。"
        return "INFO", safe
    if reply.intent == "OTC_CONSULTATION" or reply.risk_level != "SELF_CARE":
        # 未接入经过审核的个体适用性规则，不能把可售商品当成用药建议。
        return "HANDOFF", blocked_reply(version, "CAUTION")
    if evidence.unavailable:
        safe.answer = "商品信息服务暂不可用，请稍后重试。"
        return "UNAVAILABLE", safe
    if reply.intent in PRODUCT_INTENTS and evidence.supports(reply):
        safe.answer = "已查到以下商品规格，请核对后自行选择。"
        safe.recommendations = [
            item.model_copy(update={"reason": "本轮查询到的商品规格", "warnings": []})
            for item in reply.recommendations
        ]
        return "ALLOW", safe
    safe.answer = "未能核实具体商品规格，请补充商品名称或重新查询。"
    return "NO_MATCH", safe
