"""测试公共配置。

测试不依赖开发者本机的 .env：统一用显式参数构造一份测试 Settings，
再注入 app.state，避免通过 os.environ 打补丁时漏设变量、被本机 .env 污染。
"""

import pytest
from fastapi.testclient import TestClient

from app.core.config import Settings
from app.main import app
from app.services.agent_service import AgentService


def make_test_settings() -> Settings:
    """构造字段全部钉死的测试配置。

    BaseSettings 取值优先级：构造参数 > 环境变量 > .env > 字段默认值。
    这里显式传入全部字段，因此本机 .env 与 os.environ 都无法影响测试。
    """

    return Settings(
        ai_mode="mock",
        ai_routing_mode="off",
        ai_routing_strategy="rules",
        model_api_key="test-key",
        model_base_url="http://model.test",
        model="test-model",
        model_provider="openai",
        java_backend_base_url="http://java.test",
        ai_internal_token="test-token",
        ai_request_timeout_seconds=1.0,
        model_timeout_seconds=5,
        ai_round_timeout_seconds=10,
        ai_max_model_calls=6,
        ai_max_tool_calls=12,
        system_prompts="test prompt",
        agent_name="test-agent",
        prompts_version="test-v1",
    )


@pytest.fixture
def client():
    """提供使用测试配置的 HTTP 客户端。

    不使用 with 触发 lifespan，避免启动时 get_settings() 读取本机 .env、
    构建真实模型；改为手动把测试用 settings/service 放进 app.state，
    与 lifespan 中所做的赋值等价。
    """

    test_client = TestClient(app)
    settings = make_test_settings()
    test_client.app.state.settings = settings
    test_client.app.state.agent_service = AgentService(settings)
    yield test_client
