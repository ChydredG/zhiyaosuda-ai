"""调用 Java 内部药品接口的客户端。"""

import httpx
from pydantic import ValidationError

from app.core.config import Settings
from app.models.drug import (
    DrugDetail,
    DrugDetailResponse,
    DrugSearchResponse,
    DrugSku,
    DrugSkuResponse,
)


class JavaDrugClient:
    def __init__(
        self,
        settings: Settings,
        transport: httpx.AsyncBaseTransport | None = None,
    ):
        self._base_url = settings.java_backend_base_url.rstrip("/")
        self._token = settings.ai_internal_token
        self._timeout = settings.ai_request_timeout_seconds
        self._transport = transport

    async def search(
        self,
        terms: list[str],
        limit: int = 5,
    ) -> DrugSearchResponse:

        url = f"{self._base_url}/api/internal/ai/tools/drugs/search"

        try:
            async with httpx.AsyncClient(
                timeout=self._timeout,
                transport=self._transport,
            ) as client:
                response = await client.post(
                    url,
                    json={
                        "terms": terms,
                        "limit": min(max(limit, 1), 10),
                    },
                    headers={
                        "X-Internal-Token": self._token,
                    },
                )

                # raise_for_status 校验response的状态码，如果是4xx/5xx直接抛异常，2xx正常则跳过继续执行后续
                response.raise_for_status()

                # xxx.model_validate(var) 校验并新建xxx对象，将括号内var的属性赋值给该对象，相当于字典/json转对象
                return DrugSearchResponse.model_validate(
                    # 将response中的body通过json解析为python字典dict/列表list
                    response.json()
                )

        except httpx.HTTPError as exc:
            return DrugSearchResponse(
                available=False,
                error=f"Java 药品工具暂不可用：{type(exc).__name__}",
                records=[],
            )


        except (ValueError, ValidationError):
            return DrugSearchResponse(
                available=False,
                error="Java 药品工具返回的数据格式不正确",
                records=[],
            )

    async def get_detail(self, spu_id: int) -> DrugDetailResponse:
        """按 SPU ID 查询受控的 OTC 药品详情。"""

        url = f"{self._base_url}/api/internal/ai/tools/drugs/{spu_id}"

        try:
            async with httpx.AsyncClient(
                timeout=self._timeout,
                transport=self._transport,
            ) as client:
                response = await client.get(
                    url,
                    headers={"X-Internal-Token": self._token},
                )
                response.raise_for_status()

                return DrugDetailResponse(
                    available=True,
                    detail=DrugDetail.model_validate(response.json()),
                )

        except httpx.HTTPError as exc:
            return DrugDetailResponse(
                available=False,
                error=f"Java 药品详情工具暂不可用：{type(exc).__name__}",
            )
        except (ValueError, ValidationError):
            return DrugDetailResponse(
                available=False,
                error="Java 药品详情工具返回的数据格式不正确",
            )

    async def list_skus(self, spu_id: int) -> DrugSkuResponse:
        """查询指定 SPU 当前可购买的规格。"""

        url = f"{self._base_url}/api/internal/ai/tools/drugs/{spu_id}/skus"

        try:
            async with httpx.AsyncClient(
                timeout=self._timeout,
                transport=self._transport,
            ) as client:
                response = await client.get(
                    url,
                    headers={"X-Internal-Token": self._token},
                )
                response.raise_for_status()

                payload = response.json()
                if not isinstance(payload, list):
                    raise ValueError("SKU response must be a list")

                return DrugSkuResponse(
                    available=True,
                    records=[DrugSku.model_validate(item) for item in payload],
                )

        except httpx.HTTPError as exc:
            return DrugSkuResponse(
                available=False,
                error=f"Java 药品规格工具暂不可用：{type(exc).__name__}",
            )
        except (ValueError, ValidationError):
            return DrugSkuResponse(
                available=False,
                error="Java 药品规格工具返回的数据格式不正确",
            )
