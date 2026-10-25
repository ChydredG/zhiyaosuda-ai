package com.medicine.cloud.inventory.vo;

import lombok.Data;

@Data
public class InventorySkuView {
    private Long skuId;
    private String skuCode;
    private String drugName;
    private String specification;
    private Integer stockQuantity;
    private Integer lockedQuantity;
    private Integer availableQuantity;
    private Integer warningThreshold;
    private Boolean catalogUnavailable;
}
