package com.medicine.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DrugSkuVO {
    private Long id;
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
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer version;
}
