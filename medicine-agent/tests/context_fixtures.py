"""A12 使用真实编排与工具校验，只替换模型和目录网络边界。"""
from contextlib import contextmanager
import json
from unittest.mock import AsyncMock, patch

from app.clients.java_drug_client import JavaDrugClient
from app.core.llm_client import ModelStep, ToolCall
from app.models.drug import DrugDetailResponse, DrugSearchResponse, DrugSkuResponse
from tests.test_agent_service import valid_reply

NAMES = {11: "商品甲", 22: "商品乙"}


def record(spu):
    return dict(spuId=spu, genericName=NAMES[spu], otcType="OTC_A", activeIngredients=[],
                hasAvailableSku=True)


@contextmanager
def catalog():
    async def search(*, terms, limit):
        return DrugSearchResponse(available=True, records=[record(i) for i, n in NAMES.items() if n in terms])

    async def detail(spu):
        return DrugDetailResponse(available=True, detail=record(spu))

    async def sizes(spu):
        return DrugSkuResponse(available=True, records=[
            dict(spuId=spu, skuId=i, inStock=True, availableStock=2, salePrice=11)
            for i in ([101, 102] if spu == 11 else [201])])

    with patch.object(JavaDrugClient, "search", AsyncMock(side_effect=search)) as find, \
            patch.object(JavaDrugClient, "get_detail", AsyncMock(side_effect=detail)) as get, \
            patch.object(JavaDrugClient, "list_skus", AsyncMock(side_effect=sizes)) as skus:
        yield find, get, skus


async def model_step(messages, tools):
    current = [m["content"] for m in messages if m["role"] == "user"]
    assert len(current) == 1
    assert all(k not in str(messages) for k in ("TEST_PERSON", "TEST_PRIVATE_TEXT", "sourceRound",
                                                "conversationState", "prior_eligibility"))
    if "商品乙" in current[0]:
        assert "商品甲" not in str(messages) and "101" not in str(messages)
    spu = 22 if "商品乙" in current[0] else 11
    count = sum(m["role"] == "tool" for m in messages)
    if count == 0:
        return ModelStep(calls=(ToolCall("s", "search_otc_drugs", json.dumps({"keyword": NAMES[spu]})),))
    if count == 1:
        args = json.dumps({"spu_id": spu})
        return ModelStep(calls=(ToolCall("d", "get_otc_drug_detail", args),
                                ToolCall("l", "list_otc_drug_skus", args)))
    draft = valid_reply()
    draft["recommendations"][0].update(spuId=spu, skuId=101 if spu == 11 else 201)
    return ModelStep(json.dumps(draft))
