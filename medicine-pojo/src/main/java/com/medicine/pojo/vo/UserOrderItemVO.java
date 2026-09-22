package com.medicine.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/** 用户和管理员查看的订单商品快照。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserOrderItemVO {
    /** 订单明细 ID。 */
    private Long id;
    /** 药品 SPU ID。 */
    private Long spuId;
    /** 药品 SKU ID。 */
    private Long skuId;
    /** 下单时的药品名称。 */
    private String drugName;
    /** 下单时的规格。 */
    private String specification;
    /** 下单单价。 */
    private BigDecimal unitPrice;
    /** 购买数量。 */
    private Integer quantity;
    /** 该明细小计。 */
    private BigDecimal subtotalAmount;
}
