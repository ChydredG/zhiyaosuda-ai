"""FastAPI 入口，应用生命周期管理模型客户端。"""

from contextlib import asynccontextmanager

from fastapi import FastAPI
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse

from app.api.routes import router
from app.core.config import get_settings
from app.services.agent_service import AgentService


@asynccontextmanager
async def lifespan(app: FastAPI):
    """管理应用启动和关闭时需要创建、释放的对象。"""

    settings = get_settings()
    app.state.settings = settings
    app.state.agent_service = AgentService(settings)
    try:
        yield
    finally:
        await app.state.agent_service.close()


app = FastAPI(
    title="智药速达 AI Agent",
    version="0.1.0",
    description="智药速达 OTC 商品信息助手",
    lifespan=lifespan,
)
app.include_router(router)


@app.exception_handler(RequestValidationError)
async def invalid_request(request, exc):
    # FastAPI 默认错误带 input，可能回显历史和内部状态。
    return JSONResponse(status_code=422, content={"detail": "请求格式无效。"})
