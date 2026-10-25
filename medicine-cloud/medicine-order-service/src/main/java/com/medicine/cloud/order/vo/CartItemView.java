package com.medicine.cloud.order.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class CartItemView {
    private Long id;
    private Long skuId;
    private Integer quantity;
    private Integer selected;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Long spuId;
    private String drugName;
    private String genericName;
    private String specification;
    private String packageUnit;
    private String coverImageUrl;
    private BigDecimal salePrice;
    private Integer minPurchaseQuantity;
    private Integer maxPurchaseQuantity;
    private Integer availableStock;
    private Boolean valid;
    private String invalidReason;
    private BigDecimal subtotal;
}
