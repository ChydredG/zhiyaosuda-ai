package com.medicine.cloud.contract.inventory;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

public class InventoryLine {
    @NotNull
    private Long skuId;
    @NotNull
    @Min(1)
    private Integer quantity;

    public InventoryLine() {
    }

    public InventoryLine(Long skuId, Integer quantity) {
        this.skuId = skuId;
        this.quantity = quantity;
    }

    public Long getSkuId() { return skuId; }
    public void setSkuId(Long skuId) { this.skuId = skuId; }
    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
}
