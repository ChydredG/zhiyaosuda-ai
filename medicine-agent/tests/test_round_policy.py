"""单轮策略回归，模型和目录均为本地测试桩。"""
import asyncio
import json
from unittest.mock import AsyncMock

import pytest

from app.core.llm_client import AgentRunError, ChatModel, ModelStep, ToolCall
from app.clients.java_drug_client import JavaDrugClient
from app.models.chat import AgentRunRequest
from app.models.drug import DrugDetailResponse, DrugSearchResponse, DrugSkuResponse
from app.services.agent_service import AgentService
from tests.conftest import make_test_settings
from tests.test_agent_service import valid_reply


def service_with_model():
    settings = make_test_settings().model_copy(update={"ai_mode": "deepseek"})
    return AgentService(settings, model=AsyncMock(spec=ChatModel))


def request(message="查询测试商品的规格"):
    return AgentRunRequest(request_id="p0", conversation_id=1, message=message)


@pytest.mark.parametrize("stream", [True, False])
def test_a01_precheck_runs_before_model_and_tools(stream):
    service = service_with_model()
    req = request("呼 吸 困 难，顺便帮我找商品甲")

    async def run():
        if stream:
            events = [e async for e in service.stream(req)]
            assert [e["event"] for e in events] == ["phase", "phase", "result"]
            return events[-1]["data"]
        return (await service.run(req)).model_dump(by_alias=True)

    res = asyncio.run(run())
    assert res["decision"] == "HANDOFF"
    assert res["result"]["needHumanHandoff"] and not res["result"]["recommendations"]
    service._agent.model.complete.assert_not_awaited()


@pytest.mark.parametrize("patch,decision", [
    ({"riskLevel": "HIGH"}, "HANDOFF"),
    ({"riskLevel": "EMERGENCY"}, "HANDOFF"),
    ({"needHumanHandoff": True}, "HANDOFF"),
    ({"missingQuestions": ["DRAFT"]}, "ASK"),
    ({}, "NO_MATCH"),
])
def test_a02_a03_a04_never_expose_unverified_text_or_card(patch, decision):
    service = service_with_model()
    draft = valid_reply() | patch | {"answer": "DRAFT", "conversationTitle": "DRAFT"}
    service._agent.model.complete.return_value = ModelStep(json.dumps(draft))

    async def run():
        sync = (await service.run(request())).model_dump(by_alias=True)
        events = [item async for item in service.stream(request())]
        assert events[-1]["data"] == sync
        assert not any(item["event"] in {"delta", "replace"} for item in events)
        assert "DRAFT" not in json.dumps(events)
        assert sync["decision"] == decision and not sync["result"]["recommendations"]
        assert bool(sync["result"]["missingQuestions"]) == (decision == "ASK")

    asyncio.run(run())


def test_a07_invalid_result_never_emits_body():
    service = service_with_model()
    service._agent.model.complete.return_value = ModelStep('{"answer": "DRAFT"}')

    async def run():
        events = []
        with pytest.raises(AgentRunError, match='INVALID_REPLY'):
            async for event in service.stream(request()):
                events.append(event)
        assert [e["event"] for e in events] == ["phase"]

    asyncio.run(run())


def test_a09_only_real_tool_results_in_this_run_can_support_ids(monkeypatch):
    service = service_with_model()
    record = dict(spuId=12, genericName="商品甲", otcType="OTC_A", activeIngredients=[],
                  hasAvailableSku=True)
    monkeypatch.setattr(JavaDrugClient, "search", AsyncMock(return_value=DrugSearchResponse(
        available=True, records=[record])))
    monkeypatch.setattr(JavaDrugClient, "get_detail", AsyncMock(return_value=DrugDetailResponse(
        available=True, detail=record)))
    monkeypatch.setattr(JavaDrugClient, "list_skus", AsyncMock(return_value=DrugSkuResponse(
        available=True, records=[dict(spuId=12, skuId=4, inStock=True, availableStock=2, salePrice=11)])))
    # 两个并发请求返回相同 ID，只有真正查过的那一轮应该出卡。
    both_ready = asyncio.Event()

    async def invoke(messages, tools):
        if messages[1]["content"] == "with tools":
            if len(messages) == 2:
                return ModelStep(calls=(ToolCall("a", "search_otc_drugs", '{"keyword":"甲"}'),))
            if len(messages) == 4:
                return ModelStep(calls=(
                    ToolCall("b", "get_otc_drug_detail", '{"spu_id":12}'),
                    ToolCall("c", "list_otc_drug_skus", '{"spu_id":12}'),
                ))
            both_ready.set()
            await asyncio.sleep(0)
        else:
            await asyncio.wait_for(both_ready.wait(), timeout=2)
        return ModelStep(json.dumps(valid_reply()))

    service._agent.model.complete.side_effect = invoke

    async def run():
        a, b = await asyncio.gather(service.run(request("with tools")), service.run(request()))
        assert a.decision == "ALLOW" and a.result.recommendations[0].sku_id == 4
        assert b.decision == "NO_MATCH" and not b.result.recommendations

    asyncio.run(run())
