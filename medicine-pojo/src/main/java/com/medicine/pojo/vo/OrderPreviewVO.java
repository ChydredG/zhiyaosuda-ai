package com.medicine.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/** 由后端根据购物车实时计算的结算预览。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderPreviewVO {
    /** 本次结算的商品明细。 */
    private List<UserOrderItemVO> items;
    /** 商品总件数。 */
    private Integer itemCount;
    /** 商品金额。 */
    private BigDecimal itemAmount;
    /** 配送费。 */
    private BigDecimal deliveryFee;
    /** 订单总金额。 */
    private BigDecimal totalAmount;
}
