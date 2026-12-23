"""保留 SDK 的真实序列化、响应解析和连接生命周期，仅替换底层网络传输。"""

import json
import logging
from unittest.mock import AsyncMock

import httpx
import openai
import pytest
from fastapi.testclient import TestClient

from app.clients.java_drug_client import JavaDrugClient
from app.main import app
from app.models.drug import DrugDetailResponse, DrugSearchResponse, DrugSkuResponse
from tests.conftest import make_test_settings
from tests.test_agent_service import valid_reply

# SDK 2.x 和 3.x 使用的异步 HTTP 客户端可能不同。
if issubclass(openai.DefaultAsyncHttpxClient, httpx.AsyncClient):
    sdk_http = httpx
else:
    import httpx2 as sdk_http

HEADERS = {"X-Internal-Token": "test-token"}
PATH = "/internal/agent/runs"
PAYLOAD = {
    "requestId": "native-1", "conversationId": 11, "message": "查看商品甲的规格",
    "recentMessages": [{"role": "user", "content": "商品甲"}],
}


def mock_sdk(monkeypatch, handler, **options):
    settings = make_test_settings().model_copy(update={"ai_mode": "deepseek", **options})
    monkeypatch.setattr("app.main.get_settings", lambda: settings)
    real_client = openai.AsyncOpenAI
    clients = []

    def create(**kwargs):
        assert kwargs["base_url"] == "http://model.test"
        assert kwargs["max_retries"] == 0 and kwargs["timeout"] == 5
        http = sdk_http.AsyncClient(transport=sdk_http.MockTransport(handler))
        clients.append(http)
        return real_client(**kwargs, http_client=http)

    monkeypatch.setattr(openai, "AsyncOpenAI", create)
    return clients


def call(key, name, args):
    return {"id": key, "type": "function",
            "function": {"name": name, "arguments": json.dumps(args)}}


def completion(calls=None, content=None, finish=None):
    msg = {"role": "assistant", "content": content}
    if calls:
        msg["tool_calls"] = calls
    return sdk_http.Response(200, json={
        "id": "local", "object": "chat.completion", "created": 123, "model": "test-model",
        "choices": [{"index": 0, "message": msg, "finish_reason": finish or ("tool_calls" if calls else "stop")}],
    })


def sse(response):
    assert response.headers["content-type"].startswith("text/event-stream")
    frames = response.text.strip().split("\n\n")
    return [(frame.splitlines()[0][7:], json.loads(frame.splitlines()[1][6:])) for frame in frames]


@pytest.mark.parametrize("stream", [True, False])
@pytest.mark.parametrize("routing", ["off", "test"])
def test_real_sdk_search_parallel_read_and_final_reply(monkeypatch, stream, routing):
    record = dict(spuId=12, genericName="商品甲", otcType="OTC_A", activeIngredients=[],
                  hasAvailableSku=True)
    search = AsyncMock(return_value=DrugSearchResponse(available=True, records=[record]))
    detail = AsyncMock(return_value=DrugDetailResponse(available=True, detail=record))
    skus = AsyncMock(return_value=DrugSkuResponse(available=True, records=[
        dict(spuId=12, skuId=4, inStock=True, availableStock=3, salePrice="1.20")]))
    monkeypatch.setattr(JavaDrugClient, "search", search)
    monkeypatch.setattr(JavaDrugClient, "get_detail", detail)
    monkeypatch.setattr(JavaDrugClient, "list_skus", skus)
    sent = []

    async def respond(request):
        assert request.method == "POST" and request.url.path == "/chat/completions"
        assert request.headers["authorization"] == "Bearer test-key"
        body = json.loads(request.content)
        sent.append(body)
        assert body["model"] == "test-model" and not body["stream"]
        assert body["thinking"] == {"type": "disabled"}
        assert "test-token" not in str(body) and "native-1" not in str(body)
        messages = body["messages"]
        if len(sent) == 1:
            names = {t["function"]["name"] for t in body["tools"]}
            assert names == {"search_otc_drugs", "get_otc_drug_detail", "list_otc_drug_skus", "AgentReply"}
            assert messages[0]["role"] == "system" and "test prompt" in messages[0]["content"]
            assert messages[1:] == PAYLOAD["recentMessages"] + [{"role": "user", "content": PAYLOAD["message"]}]
            return completion([call("s", "search_otc_drugs", {"keyword": "商品甲"})])
        if len(sent) == 2:
            assert messages[-2]["tool_calls"][0]["id"] == "s"
            assert messages[-1]["role"] == "tool" and messages[-1]["tool_call_id"] == "s"
            assert json.loads(messages[-1]["content"])["records"][0]["spuId"] == 12
            return completion([call("d", "get_otc_drug_detail", {"spu_id": 12}),
                               call("k", "list_otc_drug_skus", {"spu_id": 12})])
        assert [m["tool_call_id"] for m in messages[-2:]] == ["d", "k"]
        assert json.loads(messages[-1]["content"])["records"][0]["skuId"] == 4
        return completion([call("final", "AgentReply", valid_reply() | {"answer": "DRAFT"})])

    clients = mock_sdk(monkeypatch, respond, ai_routing_mode=routing)
    with TestClient(app) as api:
        response = api.post(PATH + ("/stream" if stream else ""), headers=HEADERS, json=PAYLOAD)
        assert response.status_code == 200
        if stream:
            events = sse(response)
            assert [name for name, _ in events] == ["start", "phase", "phase", "result", "done"]
            data = events[-2][1]
        else:
            data = response.json()
        assert "DRAFT" not in response.text and "tool_calls" not in response.text
        assert data["requestId"] == "native-1" and data["conversationId"] == 11
        assert data["decision"] == "ALLOW" and data["mode"] == "deepseek"
        assert data["result"]["recommendations"][0]["skuId"] == 4
        assert len(sent) == 3
    assert len(clients) == 1 and clients[0].is_closed
    search.assert_awaited_once_with(terms=["商品甲"], limit=5)
    detail.assert_awaited_once_with(12)
    skus.assert_awaited_once_with(12)


@pytest.mark.parametrize("stream", [True, False])
def test_a18_private_markers_do_not_enter_traces_or_model_history(monkeypatch, caplog, stream):
    trace = "0123456789abcdef" * 2
    markers = ["TEST_PERSON", "TEST_PRIVATE_TEXT", "TEST_INTERNAL_TOKEN"]
    headers = {"X-Internal-Token": markers[2], "X-AI-Trace-Id": trace}
    payload = PAYLOAD | {"message": markers[1], "requestId": markers[0],
                         "recentMessages": [{"role": "user", "content": markers[0]}]}
    caplog.set_level(logging.INFO)
    sent = []

    async def respond(request):
        body = json.loads(request.content)
        sent.append(body)
        assert "tools" not in body and body["response_format"] == {"type": "json_object"}
        assert body["messages"][1:] == [{"role": "user", "content": markers[1]}]
        assert markers[0] not in str(body) and markers[2] not in str(body)
        return completion(content='{"primary":"TRADE.PAYMENT","certainty":"CLEAR"}')

    mock_sdk(monkeypatch, respond, ai_routing_mode="test", ai_routing_strategy="hybrid", ai_internal_token=markers[2])
    with TestClient(app) as api:
        response = api.post(PATH + ("/stream" if stream else ""), headers=headers, json=payload)
        data = sse(response)[-2][1] if stream else response.json()
        assert data["routing"] == {"version": 1, "code": "SUPPORT", "topic": "PAYMENT"}
    assert len(sent) == 1
    assert f"trace={trace}" in caplog.text and "models=1 tools=0" in caplog.text
    assert all(m not in caplog.text for m in markers)


@pytest.mark.parametrize("problem", ["truncation", "malformed", "busy", "timeout", "empty", "bad_envelope", "non_json"])
def test_invalid_or_failed_model_never_returns_draft_or_retries(monkeypatch, problem):
    attempts = 0

    async def respond(request):
        nonlocal attempts
        attempts += 1
        if problem == "busy":
            return sdk_http.Response(429, json={"error": {"message": "PRIVATE_DRAFT"}})
        if problem == "timeout":
            raise sdk_http.ReadTimeout("PRIVATE_DRAFT", request=request)
        if problem == "empty":
            return sdk_http.Response(200, json={"choices": []})
        if problem == "bad_envelope":
            return sdk_http.Response(200, json={"choices": [{"finish_reason": "stop", "message": None}]})
        if problem == "non_json":
            return sdk_http.Response(200, text="PRIVATE_DRAFT")
        if problem == "truncation":
            return completion(content=json.dumps(valid_reply()), finish="length")
        return completion(content="PRIVATE_DRAFT")

    mock_sdk(monkeypatch, respond)
    with TestClient(app) as api:
        sync = api.post(PATH, headers=HEADERS, json=PAYLOAD)
        assert sync.status_code == 502
        stream = api.post(PATH + "/stream", headers=HEADERS, json=PAYLOAD)
        assert [name for name, _ in sse(stream)] == ["start", "phase", "error"]
        assert "PRIVATE_DRAFT" not in sync.text + stream.text
    assert attempts == 2


def test_mock_lifespan_never_constructs_sdk(monkeypatch):
    settings = make_test_settings().model_copy(update={"model_api_key": "", "model": "", "model_base_url": ""})
    monkeypatch.setattr("app.main.get_settings", lambda: settings)
    monkeypatch.setattr(openai, "AsyncOpenAI", lambda **kw: pytest.fail("unexpected SDK client"))
    with TestClient(app) as api:
        assert api.get("/internal/health").json() == {"status": "UP", "mode": "mock"}
        assert api.post(PATH, headers=HEADERS, json=PAYLOAD).json()["decision"] == "MOCK"
