"""显式模型与工具循环。所有对话状态仅在当前 run 中存活。"""

from typing import Any

from pydantic import ValidationError

from app.agent.policy import Evidence
from app.core.config import Settings
from app.core.llm_client import AgentRunError, ChatModel
from app.models.chat import AgentReply, AgentRunRequest
from app.tools.registry import ToolRegistry

FINAL = "AgentReply"
FINAL_TOOL = {"type": "function", "function": {
    "name": FINAL,
    "description": "完成本轮。单独提交一个结构化草稿，不与查询工具一起调用。",
    "parameters": AgentReply.model_json_schema(by_alias=True),
}}


def parse_reply(raw: str | dict, *, function_args: bool = False) -> AgentReply:
    """兼容终态函数参数和唯一 JSON 文本，包括代码围栏与前后说明。"""
    try:
        if isinstance(raw, dict):
            return AgentReply.model_validate(raw)
        if isinstance(raw, str):
            if function_args:
                return AgentReply.model_validate_json(raw)
            start, end = raw.find("{"), raw.rfind("}")
            if 0 <= start < end:
                return AgentReply.model_validate_json(raw[start:end + 1])
    except ValidationError:
        pass
    raise AgentRunError("INVALID_REPLY")


class AgentOrchestrator:
    def __init__(self, settings: Settings, model: ChatModel, registry: ToolRegistry, prompt: str):
        self.model = model
        self.registry = registry
        self.prompt = prompt
        self.max_steps = settings.ai_max_model_calls
        self.max_calls = settings.ai_max_tool_calls
        self.timeout = settings.ai_round_timeout_seconds

    async def close(self) -> None:
        await self.model.close()

    async def run(self, request: AgentRunRequest, evidence: Evidence, *,
                  allowed: frozenset[str]) -> AgentReply:
        # AgentService 对分类和编排共用一次 wait_for。
        schemas = self.registry.schemas_for(allowed)
        messages: list[dict[str, Any]] = [{"role": "system", "content": self.prompt}]
        messages.extend(item.model_dump() for item in request.recent_messages)
        messages.append({"role": "user", "content": request.message})
        used_ids: set[str] = set()
        for step in range(evidence.model_calls, self.max_steps):
            # 预留最后一次模型调用供收尾，禁止耗尽预算后继续请求 Java。
            final_only = step == self.max_steps - 1 or len(used_ids) >= self.max_calls or evidence.unavailable
            tools = [FINAL_TOOL] if final_only else [*schemas, FINAL_TOOL]
            evidence.model_calls += 1
            response = await self.model.complete(messages, tools)
            calls = response.calls
            if not calls:
                return parse_reply(response.content or "")
            for call in calls:
                if (not isinstance(call.id, str) or not call.id.strip() or call.id in used_ids
                        or not isinstance(call.arguments, str) or not isinstance(call.name, str)):
                    raise AgentRunError("INVALID_TOOL_CALL")
                used_ids.add(call.id)

            if any(call.name == FINAL for call in calls):
                if len(calls) != 1:
                    raise AgentRunError("MIXED_FINAL_CALL")
                return parse_reply(calls[0].arguments, function_args=True)
            if final_only or len(used_ids) > self.max_calls:
                raise AgentRunError("ROUND_BUDGET_EXCEEDED")

            results = await self.registry.execute(calls, evidence, allowed=allowed)
            evidence.tool_calls += len(calls)
            messages.append({"role": "assistant", "content": response.content,
                             "tool_calls": [c.as_message() for c in calls]})
            messages.extend(results)
        raise AgentRunError("ROUND_BUDGET_EXCEEDED")
