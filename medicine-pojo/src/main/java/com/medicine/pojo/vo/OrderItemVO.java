package com.medicine.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 返回前端的订单商品快照。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderItemVO {
    /** 明细主键。 */
    private Long id;
    /** 所属订单 ID。 */
    private Long orderId;
    /** 药品 SPU ID。 */
    private Long spuId;
    /** 销售规格 SKU ID。 */
    private Long skuId;
    /** 下单时的药品名称。 */
    private String drugName;
    /** 下单时的规格。 */
    private String skuSpecification;
    /** 下单时的批准文号。 */
    private String approvalNumber;
    /** 下单时的生产企业。 */
    private String manufacturer;
    /** 下单时的 OTC 类型。 */
    private String otcType;
    /** 成交单价。 */
    private BigDecimal unitPrice;
    /** 购买数量。 */
    private Integer quantity;
    /** 商品行小计。 */
    private BigDecimal subtotalAmount;
    /** 快照创建时间。 */
    private LocalDateTime createTime;
}
