package com.medicine.pojo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 早期通用 CRUD 使用的订单明细 DTO，目前仅保留兼容性。
 * 订单明细必须由 OrdersService 根据购物车生成，客户端不能直接写入。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderItemDTO {
    /** 所属订单 ID。 */
    private Long orderId;
    /** 药品 SPU ID。 */
    private Long spuId;
    /** 销售规格 SKU ID。 */
    private Long skuId;
    /** 药品名称快照。 */
    private String drugName;
    /** 规格快照。 */
    private String skuSpecification;
    /** 批准文号快照。 */
    private String approvalNumber;
    /** 生产企业快照。 */
    private String manufacturer;
    /** OTC 类型快照。 */
    private String otcType;
    /** 成交单价。 */
    private BigDecimal unitPrice;
    /** 数量。 */
    private Integer quantity;
    /** 商品行小计。 */
    private BigDecimal subtotalAmount;
}
