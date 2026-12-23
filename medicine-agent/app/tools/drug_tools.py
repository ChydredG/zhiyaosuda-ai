"""三个只读目录工具。只能使用本轮已查到的 OTC 商品 ID。"""

from pydantic import BaseModel, ConfigDict, Field, StringConstraints
from typing import Annotated

from app.agent.policy import Evidence
from app.clients.java_drug_client import JavaDrugClient
from app.core.config import Settings
from app.tools.registry import Tool


class SearchArgs(BaseModel):
    model_config = ConfigDict(extra="forbid", strict=True)
    keyword: Annotated[str, StringConstraints(strip_whitespace=True, min_length=1, max_length=100)]
    limit: int = Field(default=5, ge=1, le=10)


class ProductArgs(BaseModel):
    model_config = ConfigDict(extra="forbid", strict=True)
    spu_id: int = Field(gt=0, le=2**63 - 1)


def build_drug_tools(settings: Settings) -> list[Tool]:
    client = JavaDrugClient(settings)

    async def search(args: SearchArgs, evidence: Evidence) -> dict:
        result = await client.search(terms=[args.keyword], limit=args.limit)
        if not result.available:
            evidence.unavailable = True
            return {"available": False, "records": []}
        records = [r for r in result.records if r.otc_type in {"OTC_A", "OTC_B"}]
        evidence.searched.update(r.spu_id for r in records)
        return {"available": True, "records": [
            r.model_dump(mode="json", by_alias=True) for r in records
        ]}

    async def detail(args: ProductArgs, evidence: Evidence) -> dict:
        spu_id = args.spu_id
        result = await client.get_detail(spu_id)
        record = result.detail
        evidence.detailed.discard(spu_id)
        if (not result.available or not record or record.spu_id != spu_id
                or record.otc_type not in {"OTC_A", "OTC_B"}):
            evidence.unavailable = True
            return {"available": False}
        evidence.detailed.add(spu_id)
        return result.model_dump(mode="json", by_alias=True)

    async def skus(args: ProductArgs, evidence: Evidence) -> dict:
        spu_id = args.spu_id
        result = await client.list_skus(spu_id)
        evidence.pairs = {pair for pair in evidence.pairs if pair[0] != spu_id}
        if not result.available or any(s.spu_id != spu_id or s.inventory_unavailable for s in result.records):
            evidence.unavailable = True
            return {"available": False, "records": []}
        for sku in result.records:
            if sku.in_stock and sku.available_stock >= (sku.min_purchase_quantity or 1):
                evidence.pairs.add((spu_id, sku.sku_id))
        return result.model_dump(mode="json", by_alias=True)

    return [
        Tool("search_otc_drugs", "搜索平台在售 OTC 商品，关键词长度为 1 到 100。", SearchArgs, search),
        Tool("get_otc_drug_detail", "按先前搜索返回的 spu_id 查询商品详情。", ProductArgs, detail, requires_search=True),
        Tool("list_otc_drug_skus", "按先前搜索返回的 spu_id 查询规格、价格和库存。", ProductArgs, skus, requires_search=True),
    ]
