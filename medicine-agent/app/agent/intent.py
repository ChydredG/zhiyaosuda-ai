"""离线意图词表和分类结果。独立于 AgentReply 以及对外请求协议。"""
from enum import Enum

from pydantic import BaseModel, ConfigDict, Field, StrictBool, computed_field, model_validator


class Category(str, Enum):
    CATALOG = "CATALOG"
    LEAFLET = "LEAFLET"
    CONSULT = "CONSULT"
    TRADE = "TRADE"
    DELIVERY = "DELIVERY"
    AFTERSALE = "AFTERSALE"
    SERVICE = "SERVICE"


class Intent(str, Enum):
    # 只允许完整路径，父类从路径派生，避免独立字段之间的矛盾。
    SEARCH = "CATALOG.SEARCH"
    SPEC = "CATALOG.SPEC"
    AVAILABILITY = "CATALOG.AVAILABILITY"
    INGREDIENT = "LEAFLET.INGREDIENT"
    INDICATION = "LEAFLET.INDICATION"
    DIRECTIONS = "LEAFLET.DIRECTIONS"
    PRECAUTION = "LEAFLET.PRECAUTION"
    STORAGE = "LEAFLET.STORAGE"
    FIT = "CONSULT.FIT"
    COMBINATION = "CONSULT.COMBINATION"
    AFTER_USE = "CONSULT.AFTER_USE"
    ASSESSMENT = "CONSULT.ASSESSMENT"
    CART = "TRADE.CART"
    STATUS = "TRADE.STATUS"
    PAYMENT = "TRADE.PAYMENT"
    CANCEL = "TRADE.CANCEL"
    COVERAGE = "DELIVERY.COVERAGE"
    TRACK = "DELIVERY.TRACK"
    DELAY = "DELIVERY.DELAY"
    EXCEPTION = "DELIVERY.EXCEPTION"
    REFUND = "AFTERSALE.REFUND"
    FULFILLMENT = "AFTERSALE.FULFILLMENT"
    QUALITY = "AFTERSALE.QUALITY"
    COMPLAINT = "AFTERSALE.COMPLAINT"
    CONTACT = "SERVICE.CONTACT"
    ACCOUNT = "SERVICE.ACCOUNT"
    USAGE = "SERVICE.USAGE"
    OTHER = "SERVICE.OTHER"

    @property
    def category(self) -> Category:
        return Category(self.value.split(".")[0])


class Target(str, Enum):
    NONE = "NONE"
    ANY = "ANY"
    SUPPORT = "SUPPORT"
    PHARMACIST = "PHARMACIST"
    CLINICIAN = "CLINICIAN"


class Action(str, Enum):
    CATALOG_READ = "CATALOG_READ"
    LEAFLET_READ = "LEAFLET_READ"
    ORDER_READ = "ORDER_READ"
    ASK = "ASK"
    GUIDE = "GUIDE"
    OFFER_CONTACT = "OFFER_CONTACT"
    URGENT_GUIDANCE = "URGENT_GUIDANCE"


class Source(str, Enum):
    MODEL = "MODEL"
    KEYWORD = "KEYWORD"
    ROLE = "ROLE"
    ABSTAIN = "ABSTAIN"


class Ambiguity(str, Enum):
    UNKNOWN = "UNKNOWN"
    CONFLICTING_TARGETS = "CONFLICTING_TARGETS"
    CONFLICTING_INTENTS = "CONFLICTING_INTENTS"


class Classification(BaseModel):
    model_config = ConfigDict(extra="forbid", frozen=True, populate_by_name=True)

    primary: Intent | None
    secondary: tuple[Intent, ...] = ()
    requested_target: Target = Field(default=Target.NONE, alias="requestedTarget")
    excluded_targets: frozenset[Target] = frozenset()
    source: Source = Source.KEYWORD
    ambiguity: Ambiguity | None = None
    refund_status: StrictBool = False
    expedited: StrictBool = False

    @computed_field
    @property
    def ambiguous(self) -> bool:
        return self.ambiguity is not None

    @model_validator(mode="after")
    def validate_intents(self):
        if self.primary in self.secondary or len(self.secondary) != len(set(self.secondary)):
            raise ValueError("主次意图不能重复")
        if self.primary is None:
            if self.secondary or not self.ambiguous or self.source != Source.ABSTAIN:
                raise ValueError("弃判必须说明原因，不能携带次意图")
        elif self.source == Source.ABSTAIN or self.ambiguity == Ambiguity.UNKNOWN:
            raise ValueError("弃判不能指定主意图")
        if Target.NONE in self.excluded_targets or self.requested_target in self.excluded_targets:
            raise ValueError("角色指定和排除冲突")
        if self.source == Source.ROLE and self.primary != Intent.CONTACT:
            raise ValueError("仅凭角色不能推断业务意图")
        if self.refund_status and Intent.REFUND not in (self.primary, *self.secondary):
            raise ValueError("非退款意图不能查询退款进度")
        return self
