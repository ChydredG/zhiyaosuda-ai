"""Agent 请求和响应的数据结构。

Pydantic 会在进入业务代码前完成类型、长度和数量校验。
alias 让 HTTP JSON 使用 Java/Vue 常见的 camelCase，Python 内部仍用 snake_case。
"""

from typing import List, Literal, Optional

from pydantic import BaseModel, ConfigDict, Field, field_validator, model_serializer, model_validator


class ApiModel(BaseModel):
    """统一配置字段别名和序列化方式。"""

    model_config = ConfigDict(populate_by_name=True)


class RecentMessage(ApiModel):
    model_config = ConfigDict(extra="forbid", strict=True)
    role: Literal["user", "assistant"]
    content: str = Field(min_length=1, max_length=4000)


class ProductRef(BaseModel):
    model_config = ConfigDict(extra="forbid", strict=True, frozen=True)
    spu_id: int = Field(alias="spuId", gt=0, le=2**63 - 1)
    sku_id: int = Field(alias="skuId", gt=0, le=2**63 - 1)


class VerifiedProduct(ProductRef):
    name: str = Field(min_length=1, max_length=100, pattern=r"\S")


class StateUpdate(BaseModel):
    """只能建议引用和枚举。来源轮次、名称和是否采纳由 Java 决定。"""
    model_config = ConfigDict(extra="forbid", strict=True, frozen=True)
    version: int = Field(ge=1, le=1)
    topic: Literal["CATALOG", "FIT", "REFUND", "TRACK", "DIRECTIONS"]
    pending: Literal["NONE", "PRODUCT", "SPEC", "SUBJECT", "ORDER", "REFUND"]
    products: list[ProductRef] = Field(max_length=3)

    @model_validator(mode="after")
    def validate_scope(self):
        allowed = {
            "EMPTY": {"NONE"}, "CATALOG": {"NONE", "PRODUCT", "SPEC"},
            "FIT": {"PRODUCT", "SUBJECT"}, "TRACK": {"ORDER"},
            "REFUND": {"NONE", "REFUND"}, "DIRECTIONS": {"NONE", "PRODUCT"},
        }
        if self.pending not in allowed[self.topic] or bool(self.products) != (
                self.topic == "CATALOG" and self.pending == "NONE"):
            raise ValueError("话题与待确认项或商品引用不匹配")
        if len({p.sku_id for p in self.products}) != len(self.products):
            raise ValueError("规格引用重复")
        return self


class ConversationState(StateUpdate):
    topic: Literal["EMPTY", "CATALOG", "FIT", "REFUND", "TRACK", "DIRECTIONS"]
    source_round: int = Field(alias="sourceRound", ge=0, le=2**31 - 1)
    products: list[VerifiedProduct] = Field(max_length=3)

    @model_validator(mode="after")
    def check_round(self):
        if (self.source_round == 0) != (self.topic == "EMPTY"):
            raise ValueError("缺少来源轮次或空状态有来源")
        return self


class AgentRunRequest(ApiModel):
    model_config = ConfigDict(extra="forbid", strict=True)
    request_id: str = Field(alias="requestId", min_length=1, max_length=64, pattern=r"\S")
    conversation_id: int = Field(alias="conversationId", gt=0, le=2**63 - 1)
    message: str = Field(min_length=1, max_length=2000, pattern=r"\S")
    recent_messages: List[RecentMessage] = Field(
        default_factory=list,
        alias="recentMessages",
        max_length=20,
    )
    conversation_state: ConversationState | None = Field(default=None, alias="conversationState")
    execution_id: str | None = Field(default=None, alias="executionId", pattern=r"^[0-9a-f]{32}$")
    task_mode: Literal["DETECT", "RESUME"] | None = Field(default=None, alias="taskMode")

    @field_validator("conversation_state", "execution_id", "task_mode")
    @classmethod
    def reject_null_state(cls, value):
        if value is None:
            raise ValueError("旧请求应省略可选字段")
        return value

    @model_serializer(mode="wrap")
    def serialize_request(self, handler):
        data = handler(self)
        if self.conversation_state is None:
            data.pop("conversationState", None)
            data.pop("conversation_state", None)
        if self.execution_id is None:
            data.pop("executionId", None)
            data.pop("execution_id", None)
        if self.task_mode is None:
            data.pop("taskMode", None)
            data.pop("task_mode", None)
        return data


class WireRequest(AgentRunRequest):
    model_config = ConfigDict(populate_by_name=False, validate_by_name=False, validate_by_alias=True)


class StopRequest(BaseModel):
    model_config = ConfigDict(extra="forbid", strict=True)
    execution_id: str = Field(alias="executionId", pattern=r"^[0-9a-f]{32}$")


TaskCode = Literal["REFUND", "STOCK", "SPEC", "SEARCH", "ORDER", "DELIVERY", "CART", "QUALITY", "PAYMENT"]


class DrugRecommendation(ApiModel):
    """模型只能返回数据库 ID 和解释，展示字段由 Java 再查询补充。"""

    model_config = ConfigDict(extra="forbid", strict=True)

    spu_id: int = Field(alias="spuId", gt=0)
    sku_id: Optional[int] = Field(default=None, alias="skuId", gt=0)
    reason: str = Field(min_length=1, max_length=300)
    warnings: List[str] = Field(default_factory=list, max_length=5)


class AgentReply(ApiModel):
    """模型草稿只能包含协议声明的字段，业务决策由服务端产生。"""

    model_config = ConfigDict(extra="forbid", strict=True)

    intent: Literal[
        "DRUG_SEARCH",
        "OTC_CONSULTATION",
        "DRUG_DETAIL",
        "SPECIFICATION_COMPARE",
        "ORDER_OR_CART_HELP",
        "OUT_OF_SCOPE",
    ]
    risk_level: Literal["SELF_CARE", "CAUTION", "HIGH", "EMERGENCY"] = Field(
        alias="riskLevel"
    )
    answer: str = Field(min_length=1, max_length=2000)
    conversation_title: str = Field(
        alias="conversationTitle",
        min_length=1,
        max_length=50,
        description=(
            "根据用户本轮需求生成的简短中文会话标题；概括症状、适用人群或用药目的，"
            "不包含姓名、电话、地址等身份信息，也不作确定性诊断"
        ),
    )
    missing_questions: List[str] = Field(
        default_factory=list,
        alias="missingQuestions",
        max_length=5,
    )
    recommendations: List[DrugRecommendation] = Field(
        default_factory=list,
        max_length=3,
    )
    need_human_handoff: bool = Field(alias="needHumanHandoff")
    disclaimer: str = Field(min_length=1, max_length=200)
    prompt_version: str = Field(alias="promptVersion")


class RoutingHint(BaseModel):
    """仅服务端生成，不能出现在 AgentReply 或模型分类结果中。"""
    model_config = ConfigDict(extra="forbid", frozen=True)
    version: Literal[1] = 1
    code: Literal[
        "ASK_ROLE", "ASK_PRODUCT", "ASK_NEED", "ASK_SUBJECT", "ASK_SPEC", "ASK_ORDER",
        "ASK_REFUND", "ASK_CHOICE", "SUPPORT", "PHARMACIST", "CLINICIAN",
        "CART", "ORDERS", "LEAFLET", "COVERAGE", "ACCOUNT", "HELP", "SCOPE", "UNAVAILABLE",
    ]
    topic: Literal["REFUND", "DELAY", "QUALITY", "PAYMENT", "COMBINATION"] | None = None

    @model_serializer(mode="wrap")
    def serialize_hint(self, handler):
        data = handler(self)
        if self.topic is None:
            data.pop("topic", None)
        return data


class AgentRunResponse(ApiModel):
    model_config = ConfigDict(extra="forbid", strict=True)
    request_id: str = Field(alias="requestId")
    conversation_id: int = Field(alias="conversationId")
    mode: Literal["mock", "deepseek"]
    result: AgentReply
    # 服务端填写，不能作为模型结构化输出字段。
    decision: Literal["ALLOW", "ASK", "HANDOFF", "NO_MATCH", "UNAVAILABLE", "INFO", "MOCK"]
    routing: RoutingHint | None = None
    state_update: StateUpdate | None = Field(default=None, alias="stateUpdate")
    deferred_tasks: list[TaskCode] = Field(default_factory=list, alias="deferredTasks", max_length=3)

    @model_serializer(mode="wrap")
    def serialize_response(self, handler):
        data = handler(self)
        if self.routing is None:
            data.pop("routing", None)
        if self.state_update is None:
            data.pop("stateUpdate", None)
            data.pop("state_update", None)
        if not self.deferred_tasks:
            data.pop("deferredTasks", None)
            data.pop("deferred_tasks", None)
        return data


class HealthResponse(ApiModel):
    status: Literal["UP"]
    mode: Literal["mock", "deepseek"]
