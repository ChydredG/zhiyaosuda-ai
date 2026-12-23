"""纯函数策略。仅读取本轮服务端前置条件，不查询业务系统，不调用工具。"""
from dataclasses import dataclass
from enum import Enum

from pydantic import BaseModel, ConfigDict, Field, StrictBool, StrictInt, field_validator

from app.agent.intent import Action, Ambiguity, Category, Classification, Intent, Target
from app.agent.intent_rules import classify
from app.agent.policy import precheck
from app.models.chat import AgentRunRequest


class OrderAccess(str, Enum):
    UNSELECTED = "UNSELECTED"
    UNAUTHORIZED = "UNAUTHORIZED"
    VERIFIED = "VERIFIED"


class Priority(str, Enum):
    NORMAL = "NORMAL"
    EXPEDITED = "EXPEDITED"


class Reason(str, Enum):
    SELECT_PRODUCT = "SELECT_PRODUCT"
    SELECT_ORDER = "SELECT_ORDER"
    SELECT_TARGET = "SELECT_TARGET"
    TARGET_CONFLICT = "TARGET_CONFLICT"
    CATALOG_UNAVAILABLE = "CATALOG_UNAVAILABLE"
    LEAFLET_UNAVAILABLE = "LEAFLET_UNAVAILABLE"
    ORDER_UNAUTHORIZED = "ORDER_UNAUTHORIZED"
    ORDER_UNAVAILABLE = "ORDER_UNAVAILABLE"
    CHANNEL_OFFLINE = "CHANNEL_OFFLINE"


class RoutingContext(BaseModel):
    """调用方确认的权限、定位与可用性。数据可用性仅针对本次要读的字段。"""
    model_config = ConfigDict(extra="forbid", frozen=True)

    blocked: StrictBool = False
    confirmed_products: StrictInt = Field(default=0, ge=0)
    catalog_available: StrictBool = False
    named_catalog_search: StrictBool = False
    leaflet_available: StrictBool = False
    order_access: OrderAccess = OrderAccess.UNSELECTED
    order_data_available: StrictBool = False
    available_targets: frozenset[Target] = frozenset()

    @field_validator("available_targets")
    @classmethod
    def concrete_channels(cls, value):
        if value & {Target.NONE, Target.ANY}:
            raise ValueError("只有具体角色可配置渠道")
        return value


CATALOG_TOOLS = frozenset({"search_otc_drugs", "get_otc_drug_detail", "list_otc_drug_skus"})


@dataclass(frozen=True)
class Route:
    suggested_action: Action
    action: Action
    suggested_target: Target = Target.NONE
    reason: Reason | Ambiguity | None = None
    priority: Priority = Priority.NORMAL

    @property
    def target(self) -> Target:
        return self.suggested_target if self.action == Action.OFFER_CONTACT else Target.NONE

    @property
    def allowed_tools(self) -> frozenset[str]:
        # 说明书和订单是未来的专用读取路径，均不授权模型调用目录工具。
        return CATALOG_TOOLS if self.action == Action.CATALOG_READ else frozenset()


_BLOCKED = Route(Action.URGENT_GUIDANCE, Action.URGENT_GUIDANCE)
_SUPPORT = {Intent.PAYMENT, Intent.DELAY, Intent.EXCEPTION, Intent.FULFILLMENT,
            Intent.QUALITY, Intent.COMPLAINT}
_SUPPORT_TOPICS = {intent for intent in Intent
                   if intent.category in (Category.TRADE, Category.DELIVERY, Category.AFTERSALE)}
_SUPPORT_TOPICS.update({Intent.ACCOUNT, Intent.USAGE})


def _contact_target(result: Classification) -> Target:
    if result.requested_target not in (Target.NONE, Target.ANY):
        return result.requested_target
    intent = result.primary
    if intent in (Intent.AFTER_USE, Intent.ASSESSMENT):
        return Target.CLINICIAN
    if intent in (Intent.FIT, Intent.COMBINATION):
        return Target.PHARMACIST
    if intent in _SUPPORT or (intent == Intent.REFUND and result.expedited):
        return Target.SUPPORT
    if result.requested_target == Target.ANY and intent in _SUPPORT_TOPICS:
        return Target.SUPPORT
    return Target.NONE


def decide(result: Classification, context: RoutingContext) -> Route:
    """给定分类的策略，可独立验收。只为主任务建议权限。"""
    if context.blocked:
        return _BLOCKED
    priority = Priority.EXPEDITED if result.expedited else Priority.NORMAL
    intent = result.primary
    if result.ambiguous or intent is None:
        return Route(Action.ASK, Action.ASK, reason=result.ambiguity, priority=priority)

    target = _contact_target(result)
    if target != Target.NONE:
        if (target in result.excluded_targets or Target.ANY in result.excluded_targets
                or (intent.category == Category.CONSULT and target == Target.SUPPORT)
                or (intent in (Intent.AFTER_USE, Intent.ASSESSMENT) and target != Target.CLINICIAN)
                or (intent in _SUPPORT_TOPICS and target != Target.SUPPORT)):
            return Route(Action.OFFER_CONTACT, Action.ASK, target, Reason.TARGET_CONFLICT, priority)
        if target not in context.available_targets:
            return Route(Action.OFFER_CONTACT, Action.GUIDE, target, Reason.CHANNEL_OFFLINE, priority)
        return Route(Action.OFFER_CONTACT, Action.OFFER_CONTACT, target, priority=priority)
    if intent == Intent.CONTACT or result.requested_target == Target.ANY:
        return Route(Action.ASK, Action.ASK, reason=Reason.SELECT_TARGET, priority=priority)

    if intent.category in (Category.CATALOG, Category.LEAFLET):
        catalog = intent.category == Category.CATALOG
        read = Action.CATALOG_READ if catalog else Action.LEAFLET_READ
        can_search = catalog and context.named_catalog_search and context.confirmed_products == 0
        if intent != Intent.SEARCH and context.confirmed_products != 1 and not can_search:
            return Route(read, Action.ASK, reason=Reason.SELECT_PRODUCT, priority=priority)
        if catalog and not context.catalog_available:
            return Route(read, Action.GUIDE, reason=Reason.CATALOG_UNAVAILABLE, priority=priority)
        if not catalog and not context.leaflet_available:
            return Route(read, Action.GUIDE, reason=Reason.LEAFLET_UNAVAILABLE, priority=priority)
        return Route(read, read, priority=priority)

    if intent in (Intent.STATUS, Intent.TRACK) or (intent == Intent.REFUND and result.refund_status):
        if context.order_access == OrderAccess.UNSELECTED:
            return Route(Action.ORDER_READ, Action.ASK, reason=Reason.SELECT_ORDER, priority=priority)
        if context.order_access != OrderAccess.VERIFIED:
            return Route(Action.ORDER_READ, Action.GUIDE, reason=Reason.ORDER_UNAUTHORIZED, priority=priority)
        if not context.order_data_available:
            return Route(Action.ORDER_READ, Action.GUIDE, reason=Reason.ORDER_UNAVAILABLE, priority=priority)
        return Route(Action.ORDER_READ, Action.ORDER_READ, priority=priority)

    return Route(Action.GUIDE, Action.GUIDE, priority=priority)


def route_request(request: AgentRunRequest, context: RoutingContext) -> tuple[Classification | None, Route]:
    """离线串联入口。附加拦截只可收紧已有预检，不能覆盖历史或当前命中。"""
    if precheck(request) or context.blocked:
        return None, _BLOCKED
    result = classify(request.message)
    return result, decide(result, context)
