import asyncio
import json
from pathlib import Path

import pytest
from pydantic import ValidationError

from app.agent.conversation import resolve
from app.agent.routing import OrderAccess, RoutingContext, decide
from app.models.chat import AgentRunRequest, AgentRunResponse, WireRequest
from app.models.drug import DrugSearchResponse, DrugSkuResponse
from tests.context_fixtures import NAMES, catalog, model_step, record
from tests.intent_baseline import DATA, MULTI_TURN
from tests.test_native_orchestrator import native_service
from tests.test_request_routing import MESSAGES, routed

EMPTY = dict(version=1, sourceRound=0, topic="EMPTY", pending="NONE", products=[])
ONE = EMPTY | dict(sourceRound=1, topic="CATALOG", products=[dict(spuId=11, skuId=101, name="商品甲")])
TWO = ONE | dict(products=[*ONE["products"], dict(spuId=22, skuId=201, name="商品乙")])
SIZES = ONE | dict(products=[*ONE["products"], dict(spuId=11, skuId=102, name="商品甲")])
HISTORY = [dict(role="user", content="TEST_PERSON TEST_PRIVATE_TEXT prior_eligibility"),
           dict(role="assistant", content="商品甲 sku101")]


def req(message, state=EMPTY, history=HISTORY):
    return AgentRunRequest(requestId="turn", conversationId=13, message=message, recentMessages=history,
                           **({} if state is None else {"conversationState": state}))


def send(service, payload, stream=False):
    async def run():
        if stream:
            events = [item async for item in service.stream(payload)]
            assert [item["event"] for item in events] == ["phase", "phase", "result"]
            return events[-1]["data"]
        return (await service.run(payload)).model_dump(by_alias=True)
    return asyncio.run(run())


def next_state(data, round_id):
    update = data["stateUpdate"]
    return update | dict(sourceRound=round_id, products=[
        item | {"name": NAMES[item["spuId"]]} for item in update["products"]])


@pytest.mark.parametrize("stream", [False, True])
def test_a12_and_a13_only_fresh_evidence_and_current_subject(stream, caplog):
    service, model = routed()
    model.complete.side_effect = model_step
    with catalog() as (search, detail, sizes):
        first = send(service, req("查一下商品甲"), stream)
        second = send(service, req("它有什么规格", next_state(first, 1)), stream)
        third = send(service, req("换个人问，查商品乙", next_state(second, 3)), stream)
        assert [r["result"]["recommendations"][0]["spuId"] for r in (first, second, third)] == [11, 11, 22]
        assert next_state(third, 5)["products"] == TWO["products"][1:]
        assert [call.kwargs["terms"] for call in search.await_args_list] == [["商品甲"], ["商品甲"], ["商品乙"]]
        assert [c.args[0] for c in detail.await_args_list] == [11, 11, 22]
        assert sizes.await_args_list == detail.await_args_list and model.complete.await_count == 6
    assert all(m not in str(third) + caplog.text for m in ("TEST_PERSON", "TEST_PRIVATE_TEXT", "prior_eligibility", "101"))


@pytest.mark.parametrize("stream", [False, True])
def test_six_cases_with_and_without_data_sources(stream):
    service, model = routed(strategy="hybrid")
    # 话题来自实际上一轮。订单和说明书在 Java 复核，这里只验证 Python 纯策略。
    refund = next_state(send(service, req("怎么申请退款"), stream), 3)
    leaflet = next_state(send(service, req("商品甲说明书的用法怎么写"), stream), 5)
    states = dict(R35=ONE, R36=TWO, R37=TWO, R38=ONE, R41=refund, R44=leaflet)
    assert set(states) == MULTI_TURN
    with catalog() as (search, detail, sizes):
        for case in DATA["cases"]:
            key = case["id"]
            if key not in states:
                continue
            request = req(case["message"], states[key])
            turn = resolve(request, enabled=True)
            expected = case["expect"]
            assert turn.labels.primary.value == expected["primary"]
            assert turn.labels.requested_target.value == expected["requestedTarget"]
            assert not turn.labels.secondary and expected["secondary"] == []
            result = send(service, request, stream)
            if key == "R35":
                assert result["stateUpdate"]["products"] == [{"spuId": 11, "skuId": 102}]
                assert result["decision"] == "ALLOW"
            else:
                assert result["routing"]["code"] == dict(R36="ASK_CHOICE", R37="ASK_PRODUCT",
                    R38="ASK_ORDER", R41="ASK_REFUND", R44="LEAFLET")[key]
                assert not result["result"]["recommendations"]
            if key in ("R38", "R44"):
                context = RoutingContext(confirmed_products=1, leaflet_available=True,
                                         order_access=OrderAccess.VERIFIED, order_data_available=True)
                route = decide(turn.labels, context)
                assert route.action.value == expected["action"] and route.target.value == expected["target"]
            else:
                assert ("CATALOG_READ" if result["decision"] == "ALLOW" else result["decision"]) == expected["action"]
                assert expected["target"] == "NONE"
        assert search.await_count == detail.await_count == sizes.await_count == 1
        continuation = next_state(send(service, req(MESSAGES["R37"], TWO), stream), 7)
        assert send(service, req("商品甲", continuation), stream)["routing"]["code"] == "PHARMACIST"
        model.complete.assert_not_awaited()


@pytest.mark.parametrize("message,state,code", [
    ("他能用商品甲吗", ONE, "ASK_SUBJECT"), ("它多少钱", SIZES, "ASK_SPEC"),
    ("它还有别的规格吗", TWO, "ASK_CHOICE"), ("我有两笔订单，查订单进度", EMPTY, "ASK_ORDER"),
    ("我说错了，它有什么规格", ONE, "ASK_PRODUCT"), ("换个人问，它有什么规格", ONE, "ASK_PRODUCT"),
    ("这次给我妈妈问，它多少钱", ONE, "ASK_PRODUCT"),
])
def test_questions_clear_old_references(message, state, code):
    service, model = routed()
    result = send(service, req(message, state))
    assert result["routing"]["code"] == code and result["stateUpdate"]["products"] == []
    model.complete.assert_not_awaited()


def test_other_sizes_are_not_a_person_and_all_previous_sizes_are_excluded():
    service, model = routed()
    with catalog():
        result = send(service, req("它还有其他规格吗？", ONE))
        assert result["stateUpdate"]["products"] == [dict(spuId=11, skuId=102)]
        result = send(service, req("它还有其它规格吗？", SIZES))
        assert result["decision"] == "NO_MATCH" and not result["result"]["recommendations"]
        same_name = TWO | {"products": [item | {"name": "同名商品"} for item in TWO["products"]]}
        assert send(service, req("它有货吗", same_name))["routing"]["code"] == "ASK_SPEC"
    model.complete.assert_not_awaited()


def test_mid_message_person_switch_and_correction_never_send_the_old_subject():
    service, model = routed()
    model.complete.side_effect = model_step
    result = send(service, req("TEST_PERSON 在用商品甲，换个人问，查商品乙", ONE))
    assert result["routing"]["code"] == "ASK_SUBJECT"
    model.complete.assert_not_awaited()
    with catalog():
        for text in ["不是商品甲，查商品乙", "不是它，查商品乙"]:
            result = send(service, req(text, ONE))
            assert result["stateUpdate"]["products"] == [dict(spuId=22, skuId=201)]


def test_no_cross_topic_permission_when_resuming_a_question():
    service, model = routed()
    model.complete.side_effect = model_step
    state = next_state(send(service, req("他能用商品甲吗")), 1)
    assert send(service, req("我本人", state))["routing"]["code"] == "PHARMACIST"
    assert send(service, req("其他人", state))["routing"]["code"] == "ASK_PRODUCT"
    result = send(service, req("这个药有哪些成分"))
    assert result["routing"]["code"] == "ASK_PRODUCT" and "stateUpdate" not in result
    model.complete.assert_not_awaited()
    with catalog():
        state = next_state(send(service, req(MESSAGES["R36"], TWO)), 3)
        assert send(service, req("商品乙", state))["stateUpdate"]["products"] == [dict(spuId=22, skuId=201)]


@pytest.mark.parametrize("mode", ["test", "off", "shadow"])
def test_disabled_context_still_filters_after_switch(mode):
    service, model = native_service(ai_routing_mode=mode)
    model.complete.side_effect = model_step
    data = send(service, req("它还有别的规格吗", None))
    assert data["routing"]["code"] == "ASK_PRODUCT" and "stateUpdate" not in data
    model.complete.assert_not_awaited()
    with catalog():
        history = HISTORY + [{"role": "user", "content": "换个人问"}]
        assert send(service, req("查商品乙", None, history))["decision"] == "ALLOW"


@pytest.mark.parametrize("message,prior", [
    ("换个人问，查商品乙", "呼 吸 困 难"), ("换人，胸痛，查商品乙", "查商品甲"),
    ("换人，查商品乙", "我没有胸痛"),  # 已知保守误拦截，单列保留
])
def test_subject_change_never_relaxes_precheck(message, prior):
    service, model = routed()
    result = send(service, req(message, ONE, [{"role": "user", "content": prior}]))
    assert result["decision"] == "HANDOFF" and "stateUpdate" not in result
    model.complete.assert_not_awaited()


@pytest.mark.parametrize("failure", ["different", "outage", "no_sizes", "budget"])
def test_old_product_never_serves_as_new_evidence(failure):
    service, model = routed(ai_max_tool_calls=2 if failure == "budget" else 5)
    with catalog() as (find, detail, sizes):
        if failure in ("different", "outage"):
            find.side_effect = None
            find.return_value = DrugSearchResponse(available=failure != "outage", records=[record(22)])
        if failure == "no_sizes":
            sizes.side_effect = None
            sizes.return_value = DrugSkuResponse(available=True, records=[])
        result = send(service, req(MESSAGES["R35"], ONE))
        assert result["decision"] == ("UNAVAILABLE" if failure in {"budget", "outage"} else "NO_MATCH")
        assert not result["result"]["recommendations"] and "stateUpdate" not in result
        assert detail.await_count == sizes.await_count == int(failure == "no_sizes")
        model.complete.assert_not_awaited()


def test_agent_and_platform_share_the_same_contract():
    agent = Path(__file__).resolve().parents[1]
    for name in ("ai-chat.schema.json", "ai-chat.examples.json"):
        platform_copy = (agent.parent / "contracts" / name).read_text("utf-8")
        agent_copy = (agent / "contracts" / name).read_text("utf-8")
        assert json.loads(agent_copy) == json.loads(platform_copy), name


def test_contract_examples_and_strict_input(client):
    examples = json.loads((Path(__file__).parents[1] / "contracts/ai-chat.examples.json").read_text("utf-8"))
    for key in ("legacy", "request"):
        parsed = WireRequest.model_validate(examples[key])
        assert WireRequest.model_validate(parsed.model_dump(by_alias=True)) == parsed
    assert AgentRunResponse.model_validate(examples["response"]).model_dump(by_alias=True) == examples["response"]
    assert examples["sse"][3]["data"] == examples["response"]
    for bad in (None, ONE | {"version": True}, ONE | {"sourceRound": 0}, ONE | {"version": 2},
                ONE | {"userId": 1}, ONE | {"pending": "ORDER"}, ONE | {"products": ONE["products"] * 2},
                ONE | {"products": [ONE["products"][0] | {"skuId": "101"}]}):
        payload = examples["request"] | {"conversationState": bad}
        with pytest.raises(ValidationError):
            WireRequest.model_validate(payload)
        for path in ("", "/stream"):
            response = client.post("/internal/agent/runs" + path, headers={"X-Internal-Token": "test-token"}, json=payload)
            assert response.status_code == 422 and response.json() == examples["httpFailure"]["body"]
    with pytest.raises(ValidationError):
        WireRequest.model_validate(examples["legacy"] | {"conversation_state": ONE})
    for extra in ({"requestId": "　"}, {"message": " "}, {"conversationId": "1"}, {"conversationId": 0},
                  {"requestId": "x" * 65}, {"message": "x" * 2001}, {"recentMessages": HISTORY * 11}):
        with pytest.raises(ValidationError):
            WireRequest.model_validate(examples["legacy"] | extra)
