"""Java 内部药品工具的请求和响应模型。"""

from decimal import Decimal
from typing import Any

from pydantic import BaseModel, ConfigDict, Field


class ToolModel(BaseModel):
    model_config = ConfigDict(populate_by_name=True)


class DrugSearchRecord(ToolModel):
    spu_id: int = Field(alias="spuId", gt=0)
    generic_name: str = Field(alias="genericName")
    trade_name: str | None = Field(default=None, alias="tradeName")
    brand_name: str | None = Field(default=None, alias="brandName")
    manufacturer: str | None = None
    otc_type: str = Field(alias="otcType")
    dosage_form: str | None = Field(default=None, alias="dosageForm")
    active_ingredients: Any = Field(alias="activeIngredients")
    indications: str | None = None
    has_available_sku: bool = Field(alias="hasAvailableSku")


class DrugSearchResponse(ToolModel):
    available: bool
    records: list[DrugSearchRecord] = Field(default_factory=list)
    error: str | None = None


class DrugDetail(ToolModel):
    """受控的 OTC 药品说明书详情。"""

    spu_id: int = Field(alias="spuId", gt=0)
    generic_name: str = Field(alias="genericName")
    trade_name: str | None = Field(default=None, alias="tradeName")
    brand_name: str | None = Field(default=None, alias="brandName")
    approval_number: str | None = Field(default=None, alias="approvalNumber")
    manufacturer: str | None = None
    otc_type: str = Field(alias="otcType")
    dosage_form: str | None = Field(default=None, alias="dosageForm")
    active_ingredients: Any = Field(alias="activeIngredients")
    indications: str | None = None
    contraindications: str | None = None
    dosage: str | None = None
    adverse_reactions: str | None = Field(default=None, alias="adverseReactions")
    interactions: str | None = None
    precautions: str | None = None
    special_populations: str | None = Field(default=None, alias="specialPopulations")
    storage_condition: str | None = Field(default=None, alias="storageCondition")


class DrugDetailResponse(ToolModel):
    available: bool
    detail: DrugDetail | None = None
    error: str | None = None


class DrugSku(ToolModel):
    """当前能够购买的药品规格。"""

    sku_id: int = Field(alias="skuId", gt=0)
    spu_id: int = Field(alias="spuId", gt=0)
    specification: str | None = None
    package_unit: str | None = Field(default=None, alias="packageUnit")
    sale_price: Decimal = Field(alias="salePrice", ge=0)
    market_price: Decimal | None = Field(default=None, alias="marketPrice", ge=0)
    available_stock: int = Field(alias="availableStock", ge=0)
    min_purchase_quantity: int | None = Field(
        default=None,
        alias="minPurchaseQuantity",
        ge=1,
    )
    max_purchase_quantity: int | None = Field(
        default=None,
        alias="maxPurchaseQuantity",
        ge=1,
    )
    in_stock: bool = Field(alias="inStock")
    inventory_unavailable: bool = Field(default=False, alias="inventoryUnavailable")


class DrugSkuResponse(ToolModel):
    available: bool
    records: list[DrugSku] = Field(default_factory=list)
    error: str | None = None
