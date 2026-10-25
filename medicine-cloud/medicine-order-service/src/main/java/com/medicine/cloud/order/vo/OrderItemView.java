package com.medicine.cloud.order.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class OrderItemView {
    private Long id;
    private Long orderId;
    private Long spuId;
    private Long skuId;
    private String drugName;
    private String specification;
    private BigDecimal unitPrice;
    private Integer quantity;
    private BigDecimal subtotalAmount;
    private LocalDateTime createTime;
}
