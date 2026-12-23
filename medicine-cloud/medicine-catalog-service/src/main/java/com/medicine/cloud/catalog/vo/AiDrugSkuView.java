package com.medicine.cloud.catalog.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class AiDrugSkuView {
    private Long skuId;
    private Long spuId;
    private String specification;
    private String packageUnit;
    private BigDecimal salePrice;
    private BigDecimal marketPrice;
    private Integer availableStock;
    private Integer minPurchaseQuantity;
    private Integer maxPurchaseQuantity;
    private boolean inStock;
    private boolean inventoryUnavailable;
}
