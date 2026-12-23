"""python -B -m tests.route_replay --output <临时文件>，仅回放仓库内的虚构消息。"""
import argparse
import asyncio
from collections import Counter
import json
from pathlib import Path
from unittest.mock import AsyncMock

from app.core.llm_client import ChatModel, ModelStep
from app.models.chat import AgentRunRequest
from app.services.agent_service import AgentService
from app.agent.intent_rules import RULE_VERSION
from tests.conftest import make_test_settings
from tests.intent_baseline import BLOCKED, SINGLE
from tests.test_agent_service import valid_reply


def stub_model():
    model = AsyncMock(spec=ChatModel)
    # 目录分支只提供无证据的终态草稿，不模拟已查到商品。
    model.complete.return_value = ModelStep(json.dumps(valid_reply()))
    return model


async def replay(mode="test"):
    settings = make_test_settings().model_copy(update={"ai_mode": "deepseek", "ai_routing_mode": mode})
    model = stub_model()
    service = AgentService(settings, model=model)
    rows = []
    try:
        for case in SINGLE + BLOCKED + [{"id": "A14", "message": "替我直接加购并提交订单"}]:
            before = model.complete.await_count
            req = AgentRunRequest(request_id=case["id"], conversation_id=13, message=case["message"])
            result = (await service.run(req)).model_dump(by_alias=True)
            count = model.complete.await_count - before
            events = [event async for event in service.stream(req)]
            assert [e["event"] for e in events] == ["phase", "phase", "result"]
            assert events[-1]["data"] == result
            assert model.complete.await_count - before == count * 2
            rows.append({"message": req.message, "calls": count, "response": result})
    finally:
        await service.close()
    return rows


async def compare():
    rows = await replay()
    off = await replay("off")
    shadow = await replay("shadow")
    assert off == shadow, "对照模式改变了结果或调用次数"
    # 不把固定桩当作旧模型识别效果。仅检查新策略是否将非目录任务误送给商品编排器。
    catalog = {"R01", "R02", "R03", "R42"}
    eligible = {row["response"]["requestId"] for row in rows if row["calls"]}
    assert eligible == catalog, eligible ^ catalog
    for row in rows:
        response = row["response"]
        assert not response["result"]["recommendations"]
        assert response["result"]["needHumanHandoff"] == (response["requestId"] in {"R39", "R40"})
    return rows


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--output", type=Path)
    args = parser.parse_args()
    cases = asyncio.run(compare())
    print("version", RULE_VERSION, "off == shadow", len(cases), "sync == SSE", len(cases))
    print("decisions", Counter(row["response"]["decision"] for row in cases))
    print("model calls per request", Counter(row["calls"] for row in cases))
    if args.output:
        args.output.write_text(json.dumps(cases, ensure_ascii=False, indent=2), encoding="utf-8")
