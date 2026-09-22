package com.medicine.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单商品快照实体。
 * 下单后不再读取实时药品名称和成交价，确保历史订单内容稳定。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("order_item")
public class OrderItem implements IdentifiableEntity {

    /** 数据库主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 所属订单 ID。 */
    private Long orderId;
    /** 下单时对应的药品 SPU ID。 */
    private Long spuId;
    /** 下单时对应的销售规格 SKU ID。 */
    private Long skuId;
    /** 药品名称快照。 */
    private String drugName;
    /** SKU 规格快照。 */
    private String skuSpecification;
    /** 批准文号快照。 */
    private String approvalNumber;
    /** 生产企业快照。 */
    private String manufacturer;
    /** OTC 类型快照。 */
    private String otcType;
    /** 下单成交单价。 */
    private BigDecimal unitPrice;
    /** 购买数量。 */
    private Integer quantity;
    /** 行小计，等于成交单价乘数量。 */
    private BigDecimal subtotalAmount;
    /** 快照创建时间。 */
    private LocalDateTime createTime;
}
