package com.medicine.cloud.order.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class CartView {
    private List<CartItemView> items;
    private Integer selectedCount;
    private BigDecimal selectedAmount;
}
