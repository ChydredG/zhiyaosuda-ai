"""2.2 隔离回归。没有真实模型、目录或真人渠道。"""
import asyncio
import json
import logging
from unittest.mock import AsyncMock

import pytest

from app.agent.policy import Evidence
from app.agent.request_routing import select_route
from app.agent.routing import CATALOG_TOOLS
from app.core.llm_client import AgentRunError, ModelStep, ToolCall
from app.services.agent_service import AgentService
from app.tools.drug_tools import SearchArgs
from app.tools.registry import Tool, ToolRegistry
from tests.conftest import make_test_settings
from tests.intent_baseline import DATA
from tests.route_replay import compare
from tests.test_agent_service import valid_reply
from tests.test_native_orchestrator import native_service, search
from tests.test_round_policy import request

MESSAGES = {c["id"]: c["message"] for c in DATA["cases"]}
MESSAGES["A14"] = "替我直接加购并提交订单"


def routed(*steps, strategy="rules", **limits):
    return native_service(*steps, ai_routing_mode="test", ai_routing_strategy=strategy, **limits)


def prediction(label, certainty="CLEAR", **extra):
    return ModelStep(json.dumps(dict(primary=label, certainty=certainty, **extra)))


@pytest.mark.parametrize("key, code", [
    ("R04", "ASK_PRODUCT"), ("R05", "LEAFLET"), ("R06", "LEAFLET"), ("R07", "LEAFLET"),
    ("R08", "LEAFLET"), ("R09", "LEAFLET"), ("R10", "PHARMACIST"),
    ("R13", "CLINICIAN"), ("R15", "ORDERS"), ("R16", "SUPPORT"),
    ("R19", "ORDERS"), ("R20", "SUPPORT"), ("R22", "ORDERS"),
    ("R24", "SUPPORT"), ("R30", "ASK_ROLE"), ("R31", "CLINICIAN"),
    ("R32", "CLINICIAN"), ("R33", "PHARMACIST"), ("R34", "SUPPORT"),
    ("R35", "ASK_PRODUCT"), ("A14", "CART"),
])
def test_template_has_no_model_or_business_calls_on_both_transports(key, code):
    service, model = routed(strategy="hybrid")
    service._agent.registry.execute = AsyncMock()
    req = request(MESSAGES[key])

    async def run():
        response = await service.run(req)
        events = [e async for e in service.stream(req)]
        assert [e["event"] for e in events] == ["phase", "phase", "result"]
        assert events[-1]["data"] == response.model_dump(by_alias=True)
        topics = {"R16": "PAYMENT", "R20": "DELAY", "R24": "QUALITY",
                  "R32": "COMBINATION", "R34": "REFUND"}
        expected = {"version": 1, "code": code}
        if key in topics:
            expected["topic"] = topics[key]
        assert response.routing.model_dump() == expected
        assert response.decision == ("ASK" if code.startswith("ASK_") else "INFO")
        assert not response.result.need_human_handoff and not response.result.recommendations
        assert "已接通" not in response.result.answer

    asyncio.run(run())
    model.complete.assert_not_awaited()
    service._agent.registry.execute.assert_not_awaited()


@pytest.mark.parametrize("mode", ["test", "shadow", "off"])
def test_mock_and_risk_skip_routing(mode, monkeypatch):
    def unexpected(*args):
        pytest.fail("unexpected routing")
    monkeypatch.setattr("app.services.agent_service.select_route", unexpected)
    monkeypatch.setattr("app.services.agent_service.classify", unexpected)
    service, model = native_service(ai_routing_mode=mode)
    mock = AgentService(make_test_settings().model_copy(update={"ai_routing_mode": mode}))
    for key in ("R39", "R40"):
        response = asyncio.run(service.run(request(MESSAGES[key])))
        assert response.decision == "HANDOFF" and "routing" not in response.model_dump()
    assert asyncio.run(mock.run(request(MESSAGES["R34"]))).decision == "MOCK"
    model.complete.assert_not_awaited()


@pytest.mark.parametrize("step, code", [
    (prediction("CATALOG.SEARCH"), "ASK_NEED"),
    (prediction("CATALOG.AVAILABILITY", "UNCERTAIN"), "ASK_NEED"),
    (prediction("CATALOG.AVAILABILITY", allowed_tools=["search_otc_drugs"]), "UNAVAILABLE"),
    (prediction("CONSULT.UNKNOWN"), "UNAVAILABLE"),
    (ModelStep(calls=(search(),)), "UNAVAILABLE"),
    (ModelStep("not JSON"), "UNAVAILABLE"),
    (AgentRunError("MODEL_UNAVAILABLE"), "UNAVAILABLE"),
])
def test_classification_never_executes_a_tool_or_fails_open(step, code):
    service, model = routed(step, strategy="hybrid")
    service._agent.registry.execute = AsyncMock()
    response = asyncio.run(service.run(request(MESSAGES["R42"])))
    assert response.routing.code == code
    assert model.complete.await_count == 1
    assert model.complete.await_args.args[1] == []
    service._agent.registry.execute.assert_not_awaited()


def test_model_may_resolve_unknown_but_cannot_grant_catalog():
    service, model = routed(prediction("CATALOG.SEARCH"), prediction("TRADE.PAYMENT"), strategy="hybrid")
    assert asyncio.run(service.run(request("那个呢"))).routing.code == "ASK_NEED"
    assert asyncio.run(service.run(request("钱划走两遍了"))).routing.code == "SUPPORT"
    assert model.complete.await_count == 2


def test_hybrid_counts_classification_in_budget_and_reserves_final():
    req = request(MESSAGES["R42"])
    service, model = routed(strategy="hybrid", ai_max_model_calls=1)
    assert asyncio.run(service.run(req)).routing.code == "ASK_NEED"
    model.complete.assert_not_awaited()
    service, model = routed(prediction("CATALOG.AVAILABILITY"), ModelStep(calls=(search(),)),
                            strategy="hybrid", ai_max_model_calls=2)
    with pytest.raises(AgentRunError, match="ROUND_BUDGET_EXCEEDED"):
        asyncio.run(service.run(req))
    assert model.complete.await_count == 2
    assert [s["function"]["name"] for s in model.complete.await_args.args[1]] == ["AgentReply"]


def test_classification_consumes_round_timeout():
    service, model = routed(strategy="hybrid", ai_round_timeout_seconds=0.05)
    cancelled = asyncio.Event()

    async def stall(*args):
        try:
            await asyncio.sleep(10)
        finally:
            cancelled.set()

    model.complete.side_effect = stall
    response = asyncio.run(service.run(request(MESSAGES["R42"])))
    assert response.routing.code == "UNAVAILABLE" and cancelled.is_set()
    assert model.complete.await_count == 1


def test_shadow_logs_only_difference_and_preserves_legacy(caplog):
    caplog.set_level(logging.INFO)
    service, model = native_service(ModelStep(json.dumps(valid_reply())), ai_routing_mode="shadow")
    response = asyncio.run(service.run(request(MESSAGES["R34"] + "TEST_PRIVATE_TEXT")))
    assert response.decision == "NO_MATCH" and "routing" not in response.model_dump()
    assert model.complete.await_count == 1
    assert "proposal=SUPPORT" in caplog.text and "TEST_PRIVATE_TEXT" not in caplog.text


def test_registry_denies_entire_batch_and_scopes_concurrent_declarations():
    handler = AsyncMock(return_value={"ok": True})
    registry = ToolRegistry([Tool(name, "test", SearchArgs, handler) for name in ("search_otc_drugs", "other")])
    allowed = frozenset({"search_otc_drugs"})
    bad = ToolCall("b", "other", '{"keyword":"商品"}')
    with pytest.raises(AgentRunError, match="TOOL_NOT_ALLOWED"):
        asyncio.run(registry.execute((search(), bad), Evidence(), allowed=allowed))
    handler.assert_not_awaited()
    service, model = routed()
    agent = service._agent
    observed = {}
    barrier = asyncio.Event()

    async def complete(messages, tools):
        observed[messages[1]["content"]] = {t["function"]["name"] for t in tools}
        if len(observed) == 2:
            barrier.set()
        await asyncio.wait_for(barrier.wait(), 1)
        return ModelStep(calls=(search(),))

    model.complete.side_effect = complete
    agent.registry = registry

    async def run():
        results = await asyncio.gather(
            agent.run(request("denied"), Evidence(), allowed=frozenset()),
            agent.run(request("allowed"), Evidence(), allowed=allowed), return_exceptions=True)
        assert str(results[0]) == "TOOL_NOT_ALLOWED"
        assert str(results[1]) == "INVALID_TOOL_CALL"

    asyncio.run(run())
    assert observed == {"denied": {"AgentReply"}, "allowed": {"AgentReply", "search_otc_drugs"}}
    handler.assert_awaited_once()


def test_r42_without_current_evidence_cannot_publish_ids():
    service, model = routed(ModelStep(json.dumps(valid_reply())))
    response = asyncio.run(service.run(request(MESSAGES["R42"])))
    assert response.decision == "NO_MATCH" and not response.result.recommendations
    assert {t["function"]["name"] for t in model.complete.await_args.args[1]} == CATALOG_TOOLS | {"AgentReply"}


@pytest.mark.parametrize("message, expected", [
    ("商品甲有货吗，我吃了很晕", "CLINICIAN"),
    ("查商品甲的库存，吃完后我眼前一黑", "CLINICIAN"),
    ("商品甲库存呢，用完感觉奇怪", "ASK_NEED"),
    ("我只想问一下商品甲的说明书和价格", "ASK_NEED"),
    ("不要商品甲，查库存", "ASK_PRODUCT"),
    ("查商品库存", "ASK_PRODUCT"),
    ("人工客服在吗", "SUPPORT"),
    ("药师在线吗", "PHARMACIST"),
    ("转人工，我能吃商品甲吗", "PHARMACIST"),
    ("转人工，我想开处方", "CLINICIAN"),
])
def test_mixed_requests_and_missing_references_do_not_grant_catalog(message, expected):
    service, model = routed(strategy="hybrid")
    reply = asyncio.run(service.run(request(message)))
    assert reply.routing.code == expected
    assert not reply.result.recommendations and not reply.result.need_human_handoff
    model.complete.assert_not_awaited()


def test_hybrid_accepts_agreement_and_passes_only_this_rounds_permissions(monkeypatch):
    service, model = routed(prediction("CATALOG.AVAILABILITY"), ModelStep(json.dumps(valid_reply())),
                            strategy="hybrid")
    original = select_route

    async def restrict(*args):
        from app.agent.routing import Route
        class SearchOnly(Route):
            @property
            def allowed_tools(self):
                return frozenset({"search_otc_drugs"})
        route = await original(*args)
        return SearchOnly(route.suggested_action, route.action)

    monkeypatch.setattr("app.services.agent_service.select_route", restrict)
    response = asyncio.run(service.run(request(MESSAGES["R42"])))
    assert response.decision == "NO_MATCH" and model.complete.await_count == 2
    assert model.complete.await_args_list[0].args[1] == []
    assert {t["function"]["name"] for t in model.complete.await_args.args[1]} == {"search_otc_drugs", "AgentReply"}


def test_shadow_matching_info_does_not_log_difference(caplog):
    caplog.set_level(logging.INFO)
    draft = valid_reply() | dict(intent="ORDER_OR_CART_HELP", recommendations=[])
    service, model = native_service(ModelStep(json.dumps(draft)), ai_routing_mode="shadow",
                                    ai_routing_strategy="hybrid")
    reply = asyncio.run(service.run(request(MESSAGES["A14"])))
    assert reply.decision == "INFO" and model.complete.await_count == 1
    assert "route_shadow_v1" not in caplog.text
    assert "routing" not in reply.model_dump(by_alias=True)


def test_replay_off_shadow_and_routed_paths():
    assert len(asyncio.run(compare())) == 37
