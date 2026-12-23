"""原生 Chat Completions 适配层。编排器只处理文本和标准函数调用。"""

from dataclasses import dataclass
from typing import Any, Protocol

from app.core.config import Settings


class AgentRunError(RuntimeError):
    """模型协议、预算或依赖异常。只使用内部固定错误码。"""


@dataclass(frozen=True)
class ToolCall:
    id: str
    name: str
    arguments: str

    def as_message(self) -> dict:
        return {"id": self.id, "type": "function",
                "function": {"name": self.name, "arguments": self.arguments}}


@dataclass(frozen=True)
class ModelStep:
    content: str | None = None
    calls: tuple[ToolCall, ...] = ()


class ChatModel(Protocol):
    async def complete(self, messages: list[dict], tools: list[dict]) -> ModelStep: ...

    async def close(self) -> None: ...


class OpenAIChatModel:
    """每个应用进程共用一个异步连接池，mock 模式不导入 SDK。"""

    def __init__(self, settings: Settings):
        from openai import AsyncOpenAI

        self._model = settings.model
        self._client = AsyncOpenAI(
            api_key=settings.model_api_key,
            base_url=settings.model_base_url,
            timeout=settings.model_timeout_seconds,
            # 一次请求只发一次，上游超时由 Java 的显式重试流程处理。
            max_retries=0,
        )

    async def close(self) -> None:
        await self._client.close()

    async def complete(self, messages: list[dict[str, Any]], tools: list[dict]) -> ModelStep:
        from openai import OpenAIError

        try:
            response = await self._client.chat.completions.create(
                model=self._model,
                messages=messages,
                **({"tools": tools} if tools else {"response_format": {"type": "json_object"}}),
                stream=False,
                extra_body={"thinking": {"type": "disabled"}},
            )
        except OpenAIError:
            # 上游异常可含输入片段，避免沿异常链回传。
            raise AgentRunError("MODEL_UNAVAILABLE") from None

        choices = getattr(response, "choices", None)
        if not isinstance(choices, list) or len(choices) != 1:
            raise AgentRunError("INVALID_CHOICE")
        choice = choices[0]
        message = getattr(choice, "message", None)
        if (getattr(choice, "finish_reason", None) not in {"stop", "tool_calls"}
                or getattr(message, "role", None) != "assistant"
                or message.refusal or message.function_call
                or (message.content is not None and not isinstance(message.content, str))):
            raise AgentRunError("INCOMPLETE_RESPONSE")
        calls = []
        for call in message.tool_calls or ():
            if getattr(call, "type", None) != "function" or not getattr(call, "function", None):
                raise AgentRunError("UNSUPPORTED_CALL")
            calls.append(ToolCall(call.id, call.function.name, call.function.arguments))
        if choice.finish_reason == "tool_calls" and not calls:
            raise AgentRunError("MISSING_TOOL_CALLS")
        return ModelStep(message.content, tuple(calls))
