package com.medicine.cloud.catalog.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class SkuSnapshotProjection {
    private Long skuId;
    private Long spuId;
    private String skuCode;
    private String genericName;
    private String tradeName;
    private String specification;
    private String packageUnit;
    private BigDecimal salePrice;
    private Integer minPurchaseQuantity;
    private Integer maxPurchaseQuantity;
    private Integer status;
    private String spuStatus;
    private Long imageId;
}
