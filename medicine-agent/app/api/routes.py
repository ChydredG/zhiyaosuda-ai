"""Agent 的 HTTP 路由。"""

import json
import logging
import re
from typing import Any, Dict

from fastapi import APIRouter, Depends, HTTPException, Request
from fastapi.responses import StreamingResponse

from app.api.dependencies import get_agent_service, verify_internal_token
from app.core.llm_client import AgentRunError
from app.models.chat import AgentRunResponse, HealthResponse, WireRequest, StopRequest
from app.services.agent_service import AgentService

router = APIRouter()
logger = logging.getLogger("uvicorn.error.agent.api")


def trace_round(http: Request) -> None:
    # 仅关联 Java 生成的随机追踪号。业务 requestId、请求正文和内部令牌均不进入日志。
    trace = http.headers.get("X-AI-Trace-Id", "")
    if re.fullmatch(r"[0-9a-f]{32}", trace):
        logger.info("agent_round trace=%s", trace)


def _sse(event: str, data: Dict[str, Any]) -> str:
    payload = json.dumps(data, ensure_ascii=False, separators=(",", ":"))
    return f"event: {event}\ndata: {payload}\n\n"


@router.get("/internal/health", response_model=HealthResponse)
async def health(service: AgentService = Depends(get_agent_service)) -> HealthResponse:
    """供开发者或 Java 后端检查 Python 服务是否已启动。"""

    return HealthResponse(status="UP", mode=service.mode)


@router.post(
    "/internal/agent/runs/cancel",
    dependencies=[Depends(verify_internal_token)],
)
async def cancel_run(request: StopRequest, http: Request, service: AgentService = Depends(get_agent_service)):
    trace_round(http)
    return await service.executions.stop(request.execution_id)


@router.post(
    "/internal/agent/runs",
    response_model=AgentRunResponse,
    dependencies=[Depends(verify_internal_token)],
)
async def run_agent(
    request: WireRequest,
    http: Request,
    service: AgentService = Depends(get_agent_service),
) -> AgentRunResponse:
    """与流式路径共用执行流程，不返回模型或工具异常正文。"""
    trace_round(http)
    try:
        return await service.run(request)
    except AgentRunError:
        logger.warning("Agent run failed: AGENT_RUN_FAILED")
        raise HTTPException(status_code=502, detail="AI 服务暂不可用，请稍后重试。") from None


@router.post(
    "/internal/agent/runs/stream",
    dependencies=[Depends(verify_internal_token)],
)
async def stream_agent(
    request: WireRequest,
    http: Request,
    service: AgentService = Depends(get_agent_service),
) -> StreamingResponse:
    """以 SSE 输出固定阶段和最终结构化结果。"""
    trace_round(http)

    async def events():
        yield _sse(
            "start",
            {
                "requestId": request.request_id,
                "conversationId": request.conversation_id,
            },
        )
        try:
            async for item in service.stream(request):
                yield _sse(item["event"], item["data"])
            yield _sse("done", {"requestId": request.request_id})
        except Exception:
            logger.error("Agent stream failed")
            yield _sse(
                "error",
                {
                    "code": "AGENT_STREAM_FAILED",
                    "message": "AI 服务暂不可用，请稍后重试。",
                    "retryable": True,
                },
            )

    return StreamingResponse(
        events(),
        media_type="text/event-stream",
        headers={
            "Cache-Control": "no-cache, no-transform",
            "X-Accel-Buffering": "no",
        },
    )
