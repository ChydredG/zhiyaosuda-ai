"""同步和 SSE 共用准入、执行与复核，单例服务不保存任何一轮的可变数据。"""

import asyncio
import logging
import re
from typing import Any, AsyncIterator, Dict

from app.agent.factory import build_agent
from app.agent.conversation import FollowUp, candidate, for_model, refresh, resolve
from app.agent.policy import DISCLAIMER, Evidence, blocked_reply, precheck, review
from app.agent.intent_rules import classify
from app.agent.intent import Intent
from app.services.executions import ExecutionRegistry
from app.agent.request_routing import proposal, select_route, template_reply
from app.agent.routing import CATALOG_TOOLS
from app.agent.workflows import load_workflows
from app.core.config import Settings
from app.core.llm_client import AgentRunError, ChatModel
from app.models.chat import AgentReply, AgentRunRequest, AgentRunResponse, RoutingHint, ConversationState

logger = logging.getLogger("uvicorn.error.agent.routing")

_RECOVERABLE = {
    Intent.REFUND: "REFUND", Intent.AVAILABILITY: "STOCK", Intent.SPEC: "SPEC",
    Intent.SEARCH: "SEARCH", Intent.STATUS: "ORDER", Intent.TRACK: "DELIVERY",
    Intent.CART: "CART", Intent.QUALITY: "QUALITY", Intent.PAYMENT: "PAYMENT",
}


class AgentService:
    def __init__(self, settings: Settings, *, model: ChatModel | None = None):
        self.mode = settings.ai_mode
        self.executions = ExecutionRegistry()
        self.routing_mode = settings.ai_routing_mode
        self.strategy = settings.ai_routing_strategy
        self.workflows = load_workflows(settings.ai_workflow_version if self.routing_mode == "test" else "builtin")
        self.prompt_version = settings.prompts_version
        self._agent = build_agent(settings, model) if self.mode == "deepseek" else None

    async def close(self) -> None:
        if self._agent is not None:
            await self._agent.close()

    async def run(self, request: AgentRunRequest) -> AgentRunResponse:
        return await self.executions.run(request.execution_id, lambda: self._run(request))

    async def _run(self, request: AgentRunRequest) -> AgentRunResponse:
        """同步与 SSE 共用同一轮准入、工具证据和最终决策。"""
        hint = None
        update = None
        tasks = []
        if precheck(request):
            decision, reply = "HANDOFF", blocked_reply(self.prompt_version)
        elif self.mode == "mock":
            decision, reply = "MOCK", self._mock_reply(request)
        elif request.task_mode and self.routing_mode != "test":
            # Java 已开启恢复功能而 Python 未就绪时，不向旧模型传递跨任务上下文。
            hint = RoutingHint(code="UNAVAILABLE")
            decision, reply = template_reply(hint, self.prompt_version)
        else:
            evidence = Evidence()
            if request.task_mode == "RESUME":
                empty = ConversationState(version=1, topic="EMPTY", pending="NONE", products=[], sourceRound=0)
                request = request.model_copy(update={
                    "conversation_state": empty if request.conversation_state else None, "recent_messages": [],
                })
            enabled = self.routing_mode == "test" and request.conversation_state is not None
            turn = resolve(request, enabled=enabled)
            try:
                decision, reply, hint = await asyncio.wait_for(
                    self._native(for_model(request), evidence, turn), timeout=self._agent.timeout)
            except asyncio.TimeoutError:
                if self.routing_mode != "test":
                    raise AgentRunError("ROUND_TIMEOUT") from None
                hint = RoutingHint(code="UNAVAILABLE")
                decision, reply = template_reply(hint, self.prompt_version)
            if self.routing_mode == "shadow":
                self._observe(request.message, decision, evidence)
            elif self.routing_mode == "test":
                if enabled:
                    update = candidate(turn, decision, reply, hint)
                if (request.task_mode == "DETECT" and decision == "INFO" and hint
                        and hint.code in {"CLINICIAN", "PHARMACIST", "SUPPORT", "ORDERS", "CART", "LEAFLET"}
                        and not turn.labels.ambiguous):
                    tasks = [_RECOVERABLE[i] for i in turn.labels.secondary if i in _RECOVERABLE][:3]
                logger.info("route_v1 code=%s decision=%s models=%d tools=%d workflow=%s tool_status=%s",
                            hint.code if hint else "CATALOG", decision, evidence.model_calls, evidence.tool_calls,
                            self.workflows.version, "UNAVAILABLE" if evidence.unavailable else "OK")
        return AgentRunResponse(request_id=request.request_id,
                                conversation_id=request.conversation_id,
                                mode=self.mode, decision=decision, result=reply, routing=hint,
                                state_update=update, deferred_tasks=tasks)

    async def _native(self, request: AgentRunRequest, evidence: Evidence, turn: FollowUp):
        if turn.hint:
            hint = self.workflows.template(turn.hint)
            return (*template_reply(hint, self.prompt_version), hint)
        if turn.product:
            if self.workflows.restrict(CATALOG_TOOLS) != CATALOG_TOOLS:
                hint = RoutingHint(code="UNAVAILABLE")
                return (*template_reply(hint, self.prompt_version), hint)
            draft = await refresh(turn, self._agent.registry, evidence,
                                  self._agent.max_calls, self.prompt_version)
            return (*review(draft, evidence, self.prompt_version), None)
        if self.routing_mode == "test":
            if turn.resumed:
                route = proposal(request.message, turn.labels)
            else:
                route = await select_route(request.message, self.strategy, self._agent.model,
                                           evidence, self._agent.max_steps, turn.labels)
            if isinstance(route, RoutingHint):
                route = self.workflows.template(route)
                return (*template_reply(route, self.prompt_version), route)
            allowed = self.workflows.restrict(route.allowed_tools)
            if allowed != route.allowed_tools:
                hint = RoutingHint(code="UNAVAILABLE")
                return (*template_reply(hint, self.prompt_version), hint)
        else:
            allowed = CATALOG_TOOLS
        draft = await self._agent.run(request, evidence, allowed=allowed)
        return (*review(draft, evidence, self.prompt_version), None)

    @staticmethod
    def _observe(message: str, decision: str, evidence: Evidence):
        # 旧路径完成后再对照，不额外调模型，也不改变结果或执行预算。
        try:
            route = proposal(message, classify(message))
            code = route.code if isinstance(route, RoutingHint) else "CATALOG"
            expected = "ALLOW" if code == "CATALOG" else ("ASK" if code.startswith("ASK_") else "INFO")
            if expected != decision or (code != "CATALOG" and evidence.tool_calls):
                logger.info("route_shadow_v1 proposal=%s legacy=%s models=%d tools=%d",
                            code, decision, evidence.model_calls, evidence.tool_calls)
        except Exception:
            logger.warning("route_shadow_v1 failed")

    async def stream(self, request: AgentRunRequest) -> AsyncIterator[Dict[str, Any]]:
        """阶段事件不含模型草稿。Java 复核后才能将 result 公开。"""
        yield self._event("phase", {"code": "ANALYZING"})
        response = await self.run(request)
        yield self._event("phase", {"code": "VERIFYING"})
        yield self._event("result", response.model_dump(by_alias=True))

    def _mock_reply(self, request: AgentRunRequest) -> AgentReply:
        """返回安全的教学回复，不冒充真实模型或药品查询结果。"""

        return AgentReply(
            intent="OTC_CONSULTATION",
            risk_level="CAUTION",
            answer=(
                "AI Agent 框架已成功运行。当前是 mock 教学模式，"
                "不会调用真实模型，也不会生成药品推荐。"
            ),
            conversation_title=self._fallback_title(request.message),
            missing_questions=[],
            recommendations=[],
            need_human_handoff=False,
            disclaimer=DISCLAIMER,
            prompt_version=self.prompt_version,
        )

    @staticmethod
    def _event(event: str, data: Dict[str, Any]) -> Dict[str, Any]:
        return {"event": event, "data": data}

    @staticmethod
    def _fallback_title(message: str) -> str:
        """mock 模式按首条消息生成稳定短标题，不调用任何模型。"""

        title = re.sub(r"\s+", " ", message).strip(" ，。！？!?；;：:")
        return title[:18] or "用药咨询"
