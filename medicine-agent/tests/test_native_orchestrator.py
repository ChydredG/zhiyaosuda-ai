"""执行预算、工具白名单、响应格式和资源清理。均不访问网络。"""

import asyncio
import json
from unittest.mock import AsyncMock

import pytest

from app.agent.orchestrator import parse_reply
from app.agent.policy import Evidence
from app.clients.java_drug_client import JavaDrugClient
from app.core.llm_client import AgentRunError, ChatModel, ModelStep, ToolCall
from app.models.drug import DrugSearchResponse
from app.services.agent_service import AgentService
from app.tools.registry import Tool, ToolRegistry
from app.tools.drug_tools import SearchArgs
from tests.conftest import make_test_settings
from tests.test_agent_service import valid_reply
from tests.test_round_policy import request


def native_service(*steps, **limits):
    cfg = make_test_settings().model_copy(update={"ai_mode": "deepseek", **limits})
    model = AsyncMock(spec=ChatModel)
    model.complete.side_effect = steps
    return AgentService(cfg, model=model), model


def search(key="s", keyword="甲"):
    return ToolCall(key, "search_otc_drugs", json.dumps({"keyword": keyword}))


@pytest.mark.parametrize("call,code", [
    (ToolCall("x", "modify_cart", "{}"), "UNKNOWN_TOOL"),
    (ToolCall("x", "search_otc_drugs", "{"), "INVALID_TOOL_ARGUMENTS"),
    (ToolCall("x", "search_otc_drugs", '{"keyword":"甲","limit":11}'), "INVALID_TOOL_ARGUMENTS"),
    (ToolCall("x", "search_otc_drugs", '{"keyword":"甲","userId":7}'), "INVALID_TOOL_ARGUMENTS"),
    (search("x", "  "), "INVALID_TOOL_ARGUMENTS"),
    (ToolCall("x", "list_otc_drug_skus", '{"spu_id":true}'), "INVALID_TOOL_ARGUMENTS"),
    (ToolCall("x", "get_otc_drug_detail", '{"spu_id":12}'), "UNVERIFIED_PRODUCT"),
    (ToolCall("x", "AgentReply", "{}"), "MIXED_FINAL_CALL"),
    (search("s", "乙"), "INVALID_TOOL_CALL"),
    (search("x"), "DUPLICATE_TOOL_IN_BATCH"),
])
def test_invalid_batch_never_starts_even_its_valid_first_call(call, code, monkeypatch):
    mock = AsyncMock()
    monkeypatch.setattr(JavaDrugClient, "search", mock)
    service, _ = native_service(ModelStep(calls=(search(), call)))
    with pytest.raises(AgentRunError, match=code):
        asyncio.run(service.run(request()))
    mock.assert_not_awaited()


@pytest.mark.parametrize("invalid", [
    "not JSON", "{}{}", "[]", {"answer": "partial"},
    valid_reply() | {"decision": "ALLOW"},
    valid_reply() | {"needHumanHandoff": "false"},
    valid_reply() | {"recommendations": [{"spuId": True, "reason": "甲"}]},
])
def test_untrusted_output_cannot_set_server_fields_or_coerce_types(invalid):
    with pytest.raises(AgentRunError, match="INVALID_REPLY"):
        parse_reply(invalid)


def test_last_model_step_is_reserved_for_final_and_never_calls_java(monkeypatch):
    mock = AsyncMock(return_value=DrugSearchResponse(available=True))
    monkeypatch.setattr(JavaDrugClient, "search", mock)
    service, model = native_service(ModelStep(calls=(search(),)),
                                    ModelStep(calls=(search("b"),)), ai_max_model_calls=2)
    with pytest.raises(AgentRunError, match="ROUND_BUDGET_EXCEEDED"):
        asyncio.run(service.run(request()))
    assert model.complete.await_count == 2
    assert [t["function"]["name"] for t in model.complete.await_args.args[1]] == ["AgentReply"]
    mock.assert_awaited_once()


def test_tool_budget_is_shared_across_batches(monkeypatch):
    mock = AsyncMock(return_value=DrugSearchResponse(available=True))
    monkeypatch.setattr(JavaDrugClient, "search", mock)
    service, _ = native_service(ModelStep(calls=(search(),)),
                                ModelStep(calls=(search("b"), search("c", "乙"))),
                                ai_max_tool_calls=2)
    with pytest.raises(AgentRunError, match="ROUND_BUDGET_EXCEEDED"):
        asyncio.run(service.run(request()))
    mock.assert_awaited_once()


def test_unavailable_tool_disables_further_lookup(monkeypatch):
    mock = AsyncMock(return_value=DrugSearchResponse(available=False))
    monkeypatch.setattr(JavaDrugClient, "search", mock)
    service, model = native_service(ModelStep(calls=(search(),)), ModelStep(json.dumps(valid_reply())))
    reply = asyncio.run(service.run(request()))
    assert reply.decision == "UNAVAILABLE"
    assert not reply.result.recommendations
    assert len(model.complete.await_args.args[1]) == 1


def test_timeout_cancels_model_and_releases_request():
    service, model = native_service(ai_round_timeout_seconds=0.05)
    cancelled = asyncio.Event()

    async def stall(messages, tools):
        try:
            await asyncio.sleep(60)
        finally:
            cancelled.set()

    model.complete.side_effect = stall
    with pytest.raises(AgentRunError, match="ROUND_TIMEOUT"):
        asyncio.run(service.run(request()))
    assert cancelled.is_set()


def test_parallel_execution_is_bounded_and_returns_in_call_order():
    active = peak = 0
    ready = asyncio.Event()

    async def handler(args, evidence):
        nonlocal active, peak
        active += 1
        peak = max(active, peak)
        if peak == 3:
            ready.set()
        await asyncio.wait_for(ready.wait(), 1)
        if args.keyword == "0":
            await asyncio.sleep(0.01)
        active -= 1
        return {"key": args.keyword}

    registry = ToolRegistry([Tool("search_otc_drugs", "test", SearchArgs, handler)])
    calls = tuple(search(str(i), str(i)) for i in range(6))
    results = asyncio.run(registry.execute(calls, Evidence(), allowed=frozenset({"search_otc_drugs"})))
    assert peak == 3
    assert [r["tool_call_id"] for r in results] == list("012345")
    assert [json.loads(r["content"])["key"] for r in results] == list("012345")


def test_tool_failure_cancels_siblings_before_return():
    started, finished = asyncio.Event(), asyncio.Event()

    async def handler(args, evidence):
        if args.keyword == "slow":
            try:
                started.set()
                await asyncio.sleep(60)
            finally:
                finished.set()
        else:
            await asyncio.wait_for(started.wait(), 1)
            raise RuntimeError("test")

    async def run():
        registry = ToolRegistry([Tool("search_otc_drugs", "test", SearchArgs, handler)])
        with pytest.raises(RuntimeError, match="test"):
            await registry.execute((search("a", "slow"), search("b", "error")), Evidence(),
                                   allowed=frozenset({"search_otc_drugs"}))
        assert finished.is_set()

    asyncio.run(run())


def test_terminal_function_must_submit_exact_json():
    call = ToolCall("final", "AgentReply", "prefix " + json.dumps(valid_reply()))
    service, _ = native_service(ModelStep(calls=(call,)))
    with pytest.raises(AgentRunError, match="INVALID_REPLY"):
        asyncio.run(service.run(request()))
