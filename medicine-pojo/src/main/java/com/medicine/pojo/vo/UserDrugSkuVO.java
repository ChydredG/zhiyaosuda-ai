package com.medicine.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserDrugSkuVO {
    private Long id;
    private String skuCode;
    private String barcode;
    private String specification;
    private String packageUnit;
    private BigDecimal salePrice;
    private BigDecimal marketPrice;
    private Integer availableStock;
    private Integer minPurchaseQuantity;
    private Integer maxPurchaseQuantity;
    private Long salesCount;
    private Boolean inStock;
}
