package com.medicine.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartVO {
    private List<CartItemVO> items;
    private Integer itemCount;
    private Integer selectedCount;
    private BigDecimal selectedAmount;
}
