"""工具声明、参数约束和受限并行执行。只接受服务端显式注册的函数。"""

import asyncio
from dataclasses import dataclass
import json
import logging
from typing import Awaitable, Callable

from pydantic import BaseModel, ValidationError

from app.agent.policy import Evidence
from app.core.llm_client import AgentRunError, ToolCall
from app.agent.routing import CATALOG_TOOLS

logger = logging.getLogger("uvicorn.error.agent.tools")


@dataclass(frozen=True)
class Tool:
    name: str
    description: str
    arguments: type[BaseModel]
    handler: Callable[..., Awaitable[dict]]
    requires_search: bool = False

    def schema(self) -> dict:
        return {"type": "function", "function": {
            "name": self.name,
            "description": self.description,
            "parameters": self.arguments.model_json_schema(),
        }}


class ToolRegistry:
    def __init__(self, tools: list[Tool]):
        self._tools = {item.name: item for item in tools}
        if len(self._tools) != len(tools) or "AgentReply" in self._tools:
            raise ValueError("工具名称重复或使用保留名称")
        self._schemas = {tool.name: tool.schema() for tool in tools}

    def schemas_for(self, allowed: frozenset[str]) -> list[dict]:
        return [schema for name, schema in self._schemas.items() if name in allowed]

    async def execute(self, calls: tuple[ToolCall, ...], evidence: Evidence, *,
                      allowed: frozenset[str]) -> list[dict]:
        # 整批先校验。不能猜测尚未返回的搜索 ID，也不能在同一批内借用并发结果。
        prepared = []
        seen = set()
        for call in calls:
            tool = self._tools.get(call.name)
            if tool is None:
                raise AgentRunError("UNKNOWN_TOOL")
            if call.name not in allowed:
                raise AgentRunError("TOOL_NOT_ALLOWED")
            try:
                args = tool.arguments.model_validate_json(call.arguments)
            except ValidationError:
                raise AgentRunError("INVALID_TOOL_ARGUMENTS") from None
            if tool.requires_search and args.spu_id not in evidence.searched:
                raise AgentRunError("UNVERIFIED_PRODUCT")
            key = (call.name, args.model_dump_json())
            if key in seen:
                raise AgentRunError("DUPLICATE_TOOL_IN_BATCH")
            seen.add(key)
            prepared.append((call.id, tool, args))

        # 每批最多 3 个并发读取，按原始 tool_call_id 顺序把结果交还模型。
        limit = asyncio.Semaphore(3)

        async def invoke(call_id: str, tool: Tool, args: BaseModel) -> dict:
            async with limit:
                name = tool.name if tool.name in CATALOG_TOOLS else "OTHER"
                try:
                    result = await tool.handler(args, evidence)
                except Exception:
                    logger.warning("tool_v1 name=%s result=ERROR", name)
                    raise
                if result.get("available") is False:
                    logger.warning("tool_v1 name=%s result=UNAVAILABLE", name)
            return {"role": "tool", "tool_call_id": call_id,
                    "content": json.dumps(result, ensure_ascii=False, allow_nan=False)}

        tasks = [asyncio.create_task(invoke(*item)) for item in prepared]
        try:
            return await asyncio.gather(*tasks)
        finally:
            # gather 中一个任务异常时不会自动取消其他任务。
            for task in tasks:
                if not task.done():
                    task.cancel()
            await asyncio.gather(*tasks, return_exceptions=True)
