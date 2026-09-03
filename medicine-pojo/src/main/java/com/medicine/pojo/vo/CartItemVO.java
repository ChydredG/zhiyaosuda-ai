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
public class CartItemVO {
    private Long id;
    private Long spuId;
    private Long skuId;
    private String drugName;
    private String genericName;
    private String specification;
    private String packageUnit;
    private BigDecimal salePrice;
    private BigDecimal marketPrice;
    private Integer quantity;
    private Boolean selected;
    private Integer availableStock;
    private Integer minPurchaseQuantity;
    private Integer maxPurchaseQuantity;
    private Boolean valid;
    private String invalidReason;
    private String coverImageUrl;
    private String source;
}
