"""FastAPI 依赖项。

依赖项用于集中取得服务对象和校验内部令牌，路由函数因此可以保持简短。
"""

from fastapi import Header, HTTPException, Request, status

from app.services.agent_service import AgentService


def get_agent_service(request: Request) -> AgentService:
    """从 FastAPI 应用状态中取得启动时创建的 AgentService。"""

    return request.app.state.agent_service


def verify_internal_token(
    request: Request,
    x_internal_token: str = Header(default="", alias="X-Internal-Token"),
) -> None:
    """校验 Java 调用 Python 时携带的内部令牌。

    这只是适合本地开发的最小实现。正式部署还应配合内网隔离、HTTPS、
    密钥轮换或请求签名，不能继续使用示例令牌。
    """

    expected = request.app.state.settings.ai_internal_token
    if not expected or x_internal_token != expected:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="内部服务令牌无效",
        )
