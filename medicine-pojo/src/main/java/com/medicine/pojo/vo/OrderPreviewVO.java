package com.medicine.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/** 购物车结算预览，不创建订单，也不会锁定库存。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderPreviewVO {
    /** 当前选中购物车项转换成的订单商品快照预览。 */
    private List<OrderItemVO> items;
    /** 商品总额。 */
    private BigDecimal itemAmount;
    /** 根据当前配送费规则计算的费用。 */
    private BigDecimal deliveryFee;
    /** 最终应付总额。 */
    private BigDecimal totalAmount;
}
