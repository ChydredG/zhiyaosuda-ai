"""一次请求内的指代解析。会话快照只能由平台从已提交的轮次构造。"""
from dataclasses import dataclass
import json
import re
import unicodedata

from app.agent.intent import Ambiguity, Category, Classification, Intent, Target
from app.agent.intent_rules import classify, positive_text
from app.agent.policy import DISCLAIMER, Evidence
from app.agent.request_routing import _MIXED, _NAMED, _PROXY
from app.agent.routing import RoutingContext, decide
from app.core.llm_client import ToolCall
from app.models.chat import (
    AgentReply, AgentRunRequest, ProductRef, RoutingHint, StateUpdate, VerifiedProduct,
)
from app.tools.registry import ToolRegistry


# 与平台 ConversationMemory 同步。宁可重新确认，也不尝试把否定前后的对象拼在一起。
_RESET = re.compile(
    r"换(?:一?个)?人|换(?:个)?对象|另一个人|别人|其他人|重新问|(?<!是)不是|说错|搞错|记错|纠正|更正|改为|改成|"
    r"(?:给|帮|替|为|轮到|改问|换成|这次是|现在是)我?(?:他|她|家人|朋友|爸|妈|父亲|母亲|孩子|小孩|老人)|"
    r"(?:轮到|改问|换成|这次是|现在是)我"
)
_SUBJECT = re.compile(r"(?<!其)他|她|家人|朋友|爸|妈|父亲|母亲|孩子|小孩|老人|谁")
_OTHER_SIZE = re.compile(r"别的|其他|其它|另外|还有什么")
_NEW_PERSON = re.compile(r"换(?:一?个)?人|换(?:个)?对象|另一个人|重新问")


def reset_scope(message: str) -> bool:
    text = re.sub(r"[\W_]+", "", unicodedata.normalize("NFKC", message))
    return bool(_RESET.search(text))


def for_model(request: AgentRunRequest) -> AgentRunRequest:
    # 原始用户历史只在受信任的预检中使用。旧协议也不能跨过换人或纠正边界。
    if (request.conversation_state is not None or request.task_mode or reset_scope(request.message)
            or any(reset_scope(m.content) or classify(m.content).secondary
                   for m in request.recent_messages if m.role == "user")):
        message = request.message
        if re.match(r"^\s*不是(?:它|这款|那个|商品|药品)", message) and _NAMED.search(positive_text(message)):
            message = positive_text(message)
        return request.model_copy(update={"message": message, "recent_messages": [], "conversation_state": None})
    return request


@dataclass(frozen=True)
class FollowUp:
    labels: Classification
    hint: RoutingHint | None = None
    product: VerifiedProduct | None = None
    excluded_sizes: frozenset[int] = frozenset()
    resumed: bool = False


def resolve(request: AgentRunRequest, *, enabled: bool) -> FollowUp:
    message = request.message
    labels = classify(message)
    changed = reset_scope(message)
    state = request.conversation_state if enabled and not changed else None
    text = positive_text(message)
    named = bool(_NAMED.search(text))
    proxy = bool(_PROXY.search(text))
    intent = labels.primary

    def ask(code):
        return FollowUp(labels, RoutingHint(code=code))

    # 同一句中混有前后两人的内容时，不把整段交给模型。预检已看过完整原文。
    compact = re.sub(r"[\W_]+", "", unicodedata.normalize("NFKC", message))
    boundary = _NEW_PERSON.search(compact)
    if boundary and (compact[:boundary.start()] not in {"", "这次", "现在", "我想", "我", "请", "再"}
                     or _NEW_PERSON.search(compact, boundary.end())):
        return ask("ASK_SUBJECT")
    if labels.requested_target != Target.NONE or labels.excluded_targets or labels.secondary:
        return FollowUp(labels)
    if labels.ambiguity == Ambiguity.UNKNOWN:
        if enabled and compact in {"别人", "其他人", "替别人", "帮其他人"}:
            return FollowUp(Classification(primary=Intent.FIT), RoutingHint(code="ASK_PRODUCT"))
        if state and state.pending == "SUBJECT" and re.fullmatch(
                r"(?:是|给|为)?(?:我自己|我本人|本人|我|自己|家人)", compact):
            return FollowUp(Classification(primary=Intent.FIT), RoutingHint(code="PHARMACIST"))
        if state and state.topic == "REFUND" and re.search(r"多久能退|什么时候能退|多久能到", text):
            labels = Classification(primary=Intent.REFUND, refund_status=True)
            return ask("ASK_REFUND")
        if state and state.topic == "DIRECTIONS" and named and re.search(r"这部分|怎么写|原文", text):
            return FollowUp(Classification(primary=Intent.DIRECTIONS), RoutingHint(code="LEAFLET"))
        if state and state.pending in {"PRODUCT", "SPEC"} and named:
            if state.topic == "FIT":
                return FollowUp(Classification(primary=Intent.FIT), RoutingHint(code="PHARMACIST"))
            if state.topic == "DIRECTIONS":
                return FollowUp(Classification(primary=Intent.DIRECTIONS), RoutingHint(code="LEAFLET"))
            if state.topic == "CATALOG" and not _MIXED.search(text) and not proxy:
                return FollowUp(Classification(primary=Intent.SEARCH), resumed=True)
        if changed or (proxy and (request.conversation_state is not None or request.recent_messages)):
            return ask("ASK_SUBJECT" if changed and not proxy else "ASK_PRODUCT")
        return FollowUp(labels)
    if labels.ambiguous:
        return FollowUp(labels)
    if enabled and intent in {Intent.STATUS, Intent.TRACK}:
        return ask("ASK_ORDER")
    if enabled and intent == Intent.REFUND and labels.refund_status and not labels.expedited:
        return ask("ASK_REFUND")
    if intent == Intent.FIT and (enabled or changed or proxy):
        if not named and (changed or proxy):
            return ask("ASK_PRODUCT")
        if named and (_SUBJECT.search(text) or (changed and "我" not in text)):
            return ask("ASK_SUBJECT")
    if intent and intent.category == Category.CATALOG and not named:
        if not proxy or _MIXED.search(text):
            return FollowUp(labels)
        products = state.products if state else []
        if not products or _SUBJECT.search(text):
            return ask("ASK_PRODUCT")
        if len({p.spu_id for p in products}) != 1:
            return ask("ASK_SPEC" if len({p.name for p in products}) == 1 else "ASK_CHOICE")
        if len(products) > 1 and intent != Intent.SPEC:
            return ask("ASK_SPEC")
        excluded = frozenset(p.sku_id for p in products if _OTHER_SIZE.search(text))
        return FollowUp(labels, product=products[0], excluded_sizes=excluded)
    return FollowUp(labels)


def candidate(turn: FollowUp, decision: str, reply: AgentReply, hint: RoutingHint | None) -> StateUpdate | None:
    """未获支持的结果清空快照。禁止从草稿或自由文本提取任何个人字段。"""
    if decision == "ALLOW":
        refs = [ProductRef(spuId=r.spu_id, skuId=r.sku_id) for r in reply.recommendations]
        return StateUpdate(version=1, topic="CATALOG", pending="NONE", products=refs)
    if hint is None:
        return None
    intent = turn.labels.primary
    topic = {
        Intent.REFUND: "REFUND", Intent.DIRECTIONS: "DIRECTIONS", Intent.TRACK: "TRACK",
        Intent.STATUS: "TRACK", Intent.FIT: "FIT", Intent.SEARCH: "CATALOG",
        Intent.AVAILABILITY: "CATALOG", Intent.SPEC: "CATALOG",
    }.get(intent)
    if not topic:
        return None
    pending = {
        "ASK_PRODUCT": "PRODUCT", "ASK_CHOICE": "PRODUCT", "ASK_SPEC": "SPEC",
        "ASK_SUBJECT": "SUBJECT", "ASK_ORDER": "ORDER", "ASK_REFUND": "REFUND",
    }.get(hint.code)
    if pending is None:
        if (topic, hint.code) not in {("REFUND", "ORDERS"), ("REFUND", "SUPPORT"),
                                     ("DIRECTIONS", "LEAFLET")}:
            return None
        pending = "NONE"
    if pending == "SUBJECT" and topic != "FIT":
        return None
    return StateUpdate(version=1, topic=topic, pending=pending, products=[])


async def refresh(turn: FollowUp, registry: ToolRegistry, evidence: Evidence,
                  budget: int, version: str) -> AgentReply:
    """只把商品名用于内部搜索。旧 ID 仅限定范围，不能填充本轮证据。"""
    product = turn.product
    route = decide(turn.labels, RoutingContext(confirmed_products=1, catalog_available=True))
    if budget < 3 or not route.allowed_tools:
        evidence.unavailable = True
    else:
        search = ToolCall("search", "search_otc_drugs", json.dumps({"keyword": product.name}))
        await registry.execute((search,), evidence, allowed=route.allowed_tools)
        evidence.tool_calls += 1
        if product.spu_id in evidence.searched and not evidence.unavailable:
            args = json.dumps({"spu_id": product.spu_id})
            calls = (ToolCall("detail", "get_otc_drug_detail", args),
                     ToolCall("skus", "list_otc_drug_skus", args))
            await registry.execute(calls, evidence, allowed=route.allowed_tools)
            evidence.tool_calls += len(calls)
    sizes = sorted(sku for spu, sku in evidence.pairs if spu == product.spu_id)
    if turn.labels.primary == Intent.AVAILABILITY:
        sizes = [sku for sku in sizes if sku == product.sku_id]
    else:
        sizes = [sku for sku in sizes if sku not in turn.excluded_sizes]
    return AgentReply(
        intent="SPECIFICATION_COMPARE", riskLevel="SELF_CARE", answer="重新核对商品规格。",
        conversationTitle="商品规格", needHumanHandoff=False, disclaimer=DISCLAIMER, promptVersion=version,
        recommendations=[{"spuId": product.spu_id, "skuId": sku, "reason": "本轮核对"} for sku in sizes[:3]],
    )
