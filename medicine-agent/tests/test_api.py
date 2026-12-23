"""最小 API 回归测试。"""

import asyncio

from app.api.routes import _sse
from app.models.chat import AgentRunRequest
from app.services.agent_service import AgentService
from tests.conftest import make_test_settings


def test_health_returns_mock_mode(client):
    response = client.get("/internal/health")

    assert response.status_code == 200
    assert response.json() == {"status": "UP", "mode": "mock"}


def test_run_requires_internal_token(client):
    response = client.post(
        "/internal/agent/runs",
        json={
            "requestId": "request-1",
            "conversationId": 1,
            "message": "我想找感冒药",
        },
    )

    assert response.status_code == 401


def test_mock_run_returns_structured_safe_result(client):
    response = client.post(
        "/internal/agent/runs",
        headers={"X-Internal-Token": "test-token"},
        json={
            "requestId": "request-2",
            "conversationId": 2,
            "message": "鼻塞一天了",
            "recentMessages": [],
        },
    )

    body = response.json()
    assert response.status_code == 200
    assert body["mode"] == "mock"
    assert body["result"]["conversationTitle"] == "鼻塞一天了"
    assert body["result"]["recommendations"] == []
    assert body["result"]["promptVersion"] == "test-v1"


def test_mock_stream_uses_sse_contract():
    service = AgentService(make_test_settings())
    request = AgentRunRequest.model_validate(
        {
            "requestId": "request-stream-1",
            "conversationId": 3,
            "message": "鼻塞一天了",
            "recentMessages": [],
        }
    )

    async def collect():
        return [item async for item in service.stream(request)]

    events = asyncio.run(collect())
    event_names = [item["event"] for item in events]
    result = next(item["data"] for item in events if item["event"] == "result")
    encoded = _sse("result", result)

    assert event_names[0] == "phase"
    assert "delta" not in event_names
    assert "replace" not in event_names
    assert result["decision"] == "MOCK"
    assert event_names[-1] == "result"
    assert "event: result\n" in encoded
    assert '"requestId":"request-stream-1"' in encoded
