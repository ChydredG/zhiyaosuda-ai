package com.medicine.cloud.catalog.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class DrugSkuView {
    private Long id;
    private Long spuId;
    private String skuCode;
    private String barcode;
    private String specification;
    private String packageUnit;
    private BigDecimal salePrice;
    private BigDecimal marketPrice;
    private Integer minPurchaseQuantity;
    private Integer maxPurchaseQuantity;
    private Integer status;
    private Integer sort;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer version;
    private Integer stockQuantity;
    private Integer lockedQuantity;
    private Integer warningThreshold;
    private Integer availableStock;
    private Boolean inStock;
    private Boolean inventoryUnavailable;
}
