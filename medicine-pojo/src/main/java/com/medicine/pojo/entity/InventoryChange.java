package com.medicine.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** SKU 库存变更流水，用于审计销售扣减、订单回库和人工调整。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("inventory_change")
public class InventoryChange implements IdentifiableEntity {
    /** 流水主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 发生变化的 SKU ID。 */
    private Long skuId;
    /** 关联订单 ID。 */
    private Long orderId;
    /** 关联订单明细 ID。 */
    private Long orderItemId;
    /** 变更类型：SALE_OUT、REFUND_IN、CANCEL_IN、MANUAL_IN、MANUAL_OUT。 */
    private String changeType;
    /** 有符号变化数量，扣减为负数、恢复为正数。 */
    private Integer changeQuantity;
    /** 唯一业务键，用于防止同一业务动作重复记账。 */
    private String businessKey;
    /** 操作者类型：ADMIN、SYSTEM。 */
    private String operatorType;
    /** 操作者 ID，系统操作时可为空。 */
    private Long operatorId;
    /** 变更原因。 */
    private String reason;
    /** 流水创建时间。 */
    private LocalDateTime createTime;
}
