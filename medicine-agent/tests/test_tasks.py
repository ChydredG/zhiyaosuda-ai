import asyncio
import logging
from unittest.mock import AsyncMock

import httpx
import pytest

from app.agent.intent_rules import classify
from app.agent.routing import decide
from app.clients.java_drug_client import JavaDrugClient
from app.core.llm_client import AgentRunError, ModelStep
from app.main import app
from app.services.executions import ExecutionRegistry
from tests.conftest import make_test_settings
from tests.intent_baseline import DATA, MULTI_TASK, context_for
from tests.test_conversation import ONE, req, send
from tests.test_native_orchestrator import search
from tests.test_request_routing import routed


@pytest.mark.parametrize("case", [c for c in DATA["cases"] if c["id"] in MULTI_TASK],
                         ids=lambda case: case["id"])
def test_defer_only_codes_after_primary_and_only_if_enabled(case):
    labels = classify(case["message"])
    route = decide(labels, context_for(case["id"]))
    assert dict(primary=labels.primary.value, secondary=[i.value for i in labels.secondary],
                requestedTarget=labels.requested_target.value, action=route.action.value,
                target=route.target.value) == case["expect"]
    service, model = routed(strategy="hybrid")
    service._agent.registry.execute = AsyncMock()
    request = req(case["message"])
    legacy = send(service, request)
    assert "deferredTasks" not in legacy
    request = request.model_copy(update={"task_mode": "DETECT"})
    data = send(service, request)
    assert data == send(service, request, stream=True)
    assert data["routing"]["code"] == route.target.value and data["decision"] == "INFO"
    assert data["deferredTasks"] == (["STOCK"] if case["id"] == "R33" else ["REFUND"])
    assert not data["result"]["recommendations"] and not data["result"]["needHumanHandoff"]
    assert all(x not in str(data) for x in ["TEST_PERSON", "TEST_PRIVATE_TEXT", "商品甲", "商品乙"])
    model.complete.assert_not_awaited()
    service._agent.registry.execute.assert_not_awaited()


@pytest.mark.parametrize("message,expected", [
    ("先帮我退钱，商品封口破损，还要退款，查一下库存", ["REFUND", "STOCK"]),
    ("查商品乙，我吃了不舒服，申请退款", ["REFUND", "SEARCH"]),
    ("我能用商品甲吗？不要退款", []),
    ("这药适合我吗，还是申请退款", []),
    ("商品破损我要退款，现在呼吸困难", []),
    ("替我直接加购并提交订单", []),
])
def test_deduplication_and_guards(message, expected):
    service, model = routed()
    result = send(service, req(message).model_copy(update={"task_mode": "DETECT"}))
    assert result.get("deferredTasks", []) == expected
    if "呼吸困难" in message:
        assert result["decision"] == "HANDOFF"
    if "直接加购" in message:
        assert result["routing"]["code"] == "CART"
    assert not result["result"]["recommendations"]
    model.complete.assert_not_awaited()


@pytest.mark.parametrize("question,code", [
    ("查商品库存", "ASK_PRODUCT"), ("查商品规格", "ASK_PRODUCT"), ("查商品", "ASK_PRODUCT"),
    ("怎么申请退款", "ORDERS"), ("查订单状态", "ASK_ORDER"), ("查物流", "ASK_ORDER"),
    ("查看购物车", "CART"), ("商品有质量问题", "SUPPORT"), ("支付异常", "SUPPORT"),
])
def test_resume_rechecks_without_cross_task_data(question, code):
    service, model = routed()
    request = req(question, ONE).model_copy(update={"task_mode": "RESUME"})
    data = send(service, request)
    assert data["routing"]["code"] == code and "deferredTasks" not in data
    assert "商品甲" not in str(data) and "101" not in str(data)
    if code == "ASK_PRODUCT":
        assert data["stateUpdate"]["pending"] == "PRODUCT"
    risk = req(question, ONE, [{"role": "user", "content": "呼吸困难"}]).model_copy(update={"task_mode": "RESUME"})
    assert send(service, risk)["decision"] == "HANDOFF"
    model.complete.assert_not_awaited()


@pytest.mark.parametrize("stream", [False, True])
def test_a17_stop_http_operation_closes_tool_and_never_publishes(monkeypatch, caplog, stream):
    caplog.set_level(logging.INFO)
    started, released = asyncio.Event(), asyncio.Event()
    service, model = routed(ModelStep(calls=(search(),)))
    monkeypatch.setattr(app.state, "agent_service", service, raising=False)
    monkeypatch.setattr(app.state, "settings", make_test_settings(), raising=False)

    async def read(*args, **kwargs):
        started.set()
        try:
            await asyncio.sleep(10)
        finally:
            released.set()
    monkeypatch.setattr(JavaDrugClient, "search", read)
    key = "a" * 32
    payload = dict(requestId="TEST_PERSON", conversationId=13, message="查商品甲库存 TEST_PRIVATE_TEXT",
                   executionId=key, taskMode="DETECT")
    headers = {"X-Internal-Token": "test-token"}

    async def run():
        url = "/internal/agent/runs"
        async with httpx.AsyncClient(transport=httpx.ASGITransport(app=app), base_url="http://test") as api:
            active = asyncio.create_task(api.post(url + ("/stream" if stream else ""), headers=headers, json=payload))
            await asyncio.wait_for(started.wait(), timeout=2)
            assert (await api.post(url + "/cancel", json={"executionId": key})).status_code == 401
            assert not released.is_set()
            wrong = await api.post(url + "/cancel", headers=headers, json={"executionId": "b" * 32})
            assert not wrong.json()["stopped"] and not released.is_set()
            ack = await api.post(url + "/cancel", headers=headers, json={"executionId": key})
            assert ack.json()["stopped"] and released.is_set()
            response = await asyncio.wait_for(active, timeout=2)
            if stream:
                assert "event: error" in response.text and "event: result" not in response.text
            else:
                assert response.status_code == 502
            assert not service.executions._active
            assert (await api.post(url, headers=headers, json=payload)).status_code == 502
            assert model.complete.await_count == 1

    asyncio.run(run())
    assert all(m not in caplog.text for m in ["TEST_PERSON", "TEST_PRIVATE_TEXT", key, "test-token"])


def test_pre_cancel_and_duplicate_execution_do_not_cancel_neighbour():
    async def run():
        registry = ExecutionRegistry()
        await registry.stop("first")
        operation = AsyncMock()
        with pytest.raises(AgentRunError):
            await registry.run("first", operation)
        operation.assert_not_called()
        wait = asyncio.Event()
        neighbour = asyncio.create_task(registry.run("other", wait.wait))
        await asyncio.sleep(0)
        with pytest.raises(AgentRunError):
            await registry.run("other", operation)
        await registry.stop("first")
        wait.set()
        assert await neighbour
    asyncio.run(run())


def test_verified_stock_resume_needs_a_fresh_name_and_new_evidence():
    from tests.context_fixtures import catalog, model_step
    from tests.test_conversation import next_state
    service, model = routed()
    model.complete.side_effect = model_step
    request = req("查商品库存", ONE).model_copy(update={"task_mode": "RESUME"})
    with catalog() as (search_tool, detail, sizes):
        ask = send(service, request)
        assert ask["routing"]["code"] == "ASK_PRODUCT"
        search_tool.assert_not_awaited()
        follow = req("商品乙", next_state(ask, 7)).model_copy(update={"task_mode": "DETECT"})
        result = send(service, follow)
        assert result["stateUpdate"]["products"] == [dict(spuId=22, skuId=201)]
        detail.assert_awaited_once_with(22)
        sizes.assert_awaited_once_with(22)


def test_rollback_filters_previous_mixed_task_before_model():
    from tests.context_fixtures import catalog, model_step
    service, model = routed()
    model.complete.side_effect = model_step
    history = [dict(role="user", content="TEST_PERSON 能用商品甲吗，查询退款")]
    with catalog():
        result = send(service, req("查商品乙", None, history))
        assert result["decision"] == "ALLOW" and "deferredTasks" not in result


def test_task_contract_only_accepts_the_internal_vocabulary(client):
    for extra in (dict(executionId="x"), dict(taskMode="DELETE"), dict(deferredTasks=["STOCK"]),
                  dict(taskMode=None), dict(executionId=None)):
        response = client.post("/internal/agent/runs", headers={"X-Internal-Token": "test-token"},
                               json=dict(requestId="test", conversationId=13, message="查库存") | extra)
        assert response.status_code == 422
    response = client.post("/internal/agent/runs/cancel", headers={"X-Internal-Token": "test-token"},
                           json=dict(executionId="a"*32, conversationId=13))
    assert response.status_code == 422
