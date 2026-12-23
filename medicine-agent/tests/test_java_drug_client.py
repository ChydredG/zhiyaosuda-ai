"""Java 药品内部接口客户端测试。"""

import asyncio
import json

import httpx
import pytest

from app.clients.java_drug_client import JavaDrugClient
from app.core.config import Settings
from app.tools.drug_tools import build_drug_tools


def settings() -> Settings:
    """显式提供测试配置，避免测试依赖开发者本机的真实服务。"""

    return Settings(
        ai_mode="mock",
        model_api_key="test-key",
        model_base_url="http://model.test",
        model="test-model",
        model_provider="openai",
        java_backend_base_url="http://java.test",
        ai_internal_token="test-token",
        ai_request_timeout_seconds=1.0,
        system_prompts="test prompt",
        agent_name="test-agent",
        prompts_version="test-v1",
    )


def run_search(transport: httpx.AsyncBaseTransport):
    client = JavaDrugClient(settings(), transport=transport)
    return asyncio.run(client.search(["感冒"], limit=5))


def run_detail(transport: httpx.AsyncBaseTransport):
    client = JavaDrugClient(settings(), transport=transport)
    return asyncio.run(client.get_detail(100))


def run_skus(transport: httpx.AsyncBaseTransport):
    client = JavaDrugClient(settings(), transport=transport)
    return asyncio.run(client.list_skus(100))


def test_search_returns_typed_records_and_sends_contract_fields():
    async def handler(request: httpx.Request) -> httpx.Response:
        assert request.headers["X-Internal-Token"] == "test-token"
        assert json.loads(request.content) == {
            "terms": ["感冒"],
            "limit": 5,
        }
        return httpx.Response(
            200,
            json={
                "available": True,
                "records": [
                    {
                        "spuId": 100,
                        "genericName": "测试感冒药",
                        "tradeName": None,
                        "brandName": "测试品牌",
                        "manufacturer": "测试厂家",
                        "otcType": "OTC_B",
                        "dosageForm": "片剂",
                        "activeIngredients": [],
                        "indications": "测试适应症",
                        "hasAvailableSku": True,
                    }
                ],
            },
        )

    result = run_search(httpx.MockTransport(handler))

    assert result.available is True
    assert len(result.records) == 1
    assert result.records[0].spu_id == 100
    assert result.records[0].generic_name == "测试感冒药"


def test_search_keeps_normal_empty_result_distinct_from_failure():
    async def handler(request: httpx.Request) -> httpx.Response:
        return httpx.Response(200, json={"available": True, "records": []})

    result = run_search(httpx.MockTransport(handler))

    assert result.available is True
    assert result.records == []
    assert result.error is None


@pytest.mark.parametrize("status_code", [401, 500])
def test_search_converts_http_error_to_unavailable(status_code: int):
    async def handler(request: httpx.Request) -> httpx.Response:
        return httpx.Response(status_code)

    result = run_search(httpx.MockTransport(handler))

    assert result.available is False
    assert result.records == []
    assert result.error is not None


def test_search_converts_timeout_to_unavailable():
    async def handler(request: httpx.Request) -> httpx.Response:
        raise httpx.ConnectTimeout("timeout", request=request)

    result = run_search(httpx.MockTransport(handler))

    assert result.available is False
    assert "ConnectTimeout" in result.error


@pytest.mark.parametrize(
    "response",
    [
        httpx.Response(200, content=b"not-json"),
        httpx.Response(200, json={"available": True, "records": [{}]}),
    ],
)
def test_search_converts_invalid_response_to_unavailable(response: httpx.Response):
    async def handler(request: httpx.Request) -> httpx.Response:
        return response

    result = run_search(httpx.MockTransport(handler))

    assert result.available is False
    assert result.records == []
    assert result.error == "Java 药品工具返回的数据格式不正确"


def test_detail_returns_typed_detail_and_sends_token():
    async def handler(request: httpx.Request) -> httpx.Response:
        assert request.method == "GET"
        assert request.url.path == "/api/internal/ai/tools/drugs/100"
        assert request.headers["X-Internal-Token"] == "test-token"
        return httpx.Response(
            200,
            json={
                "spuId": 100,
                "genericName": "测试感冒药",
                "tradeName": None,
                "brandName": "测试品牌",
                "approvalNumber": "国药准字测试号",
                "manufacturer": "测试厂家",
                "otcType": "OTC_B",
                "dosageForm": "颗粒剂",
                "activeIngredients": ["测试成分"],
                "indications": "测试适应症",
                "contraindications": "测试禁忌",
                "dosage": "开水冲服",
                "adverseReactions": None,
                "interactions": None,
                "precautions": "请阅读说明书",
                "specialPopulations": None,
                "storageCondition": "密封保存",
            },
        )

    result = run_detail(httpx.MockTransport(handler))

    assert result.available is True
    assert result.detail is not None
    assert result.detail.spu_id == 100
    assert result.detail.dosage == "开水冲服"


def test_detail_converts_invalid_response_to_unavailable():
    async def handler(request: httpx.Request) -> httpx.Response:
        return httpx.Response(200, json={"spuId": 100})

    result = run_detail(httpx.MockTransport(handler))

    assert result.available is False
    assert result.detail is None
    assert result.error == "Java 药品详情工具返回的数据格式不正确"


def test_skus_returns_typed_records():
    async def handler(request: httpx.Request) -> httpx.Response:
        assert request.method == "GET"
        assert request.url.path == "/api/internal/ai/tools/drugs/100/skus"
        return httpx.Response(
            200,
            json=[
                {
                    "skuId": 200,
                    "spuId": 100,
                    "specification": "10袋/盒",
                    "packageUnit": "盒",
                    "salePrice": 19.90,
                    "marketPrice": 22.00,
                    "availableStock": 8,
                    "minPurchaseQuantity": 1,
                    "maxPurchaseQuantity": 10,
                    "inStock": True,
                }
            ],
        )

    result = run_skus(httpx.MockTransport(handler))

    assert result.available is True
    assert len(result.records) == 1
    assert result.records[0].sku_id == 200
    assert result.records[0].available_stock == 8


def test_skus_rejects_non_list_response():
    async def handler(request: httpx.Request) -> httpx.Response:
        return httpx.Response(200, json={"records": []})

    result = run_skus(httpx.MockTransport(handler))

    assert result.available is False
    assert result.records == []
    assert result.error == "Java 药品规格工具返回的数据格式不正确"


def test_all_drug_tools_are_registered():
    tools = build_drug_tools(settings())

    assert [item.name for item in tools] == [
        "search_otc_drugs",
        "get_otc_drug_detail",
        "list_otc_drug_skus",
    ]
