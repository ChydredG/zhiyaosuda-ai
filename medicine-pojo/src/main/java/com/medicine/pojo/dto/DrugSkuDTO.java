package com.medicine.pojo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DrugSkuDTO {
    private Long spuId;
    private String skuCode;
    private String barcode;
    private String specification;
    private String packageUnit;
    private BigDecimal salePrice;
    private BigDecimal marketPrice;
    private Integer stockQuantity;
    private Integer lockedQuantity;
    private Integer warningThreshold;
    private Integer minPurchaseQuantity;
    private Integer maxPurchaseQuantity;
    private Integer status;
    private Integer sort;
    private Long salesCount;
    private Integer version;
}
