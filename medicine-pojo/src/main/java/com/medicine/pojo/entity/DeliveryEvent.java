package com.medicine.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** 配送状态变更事件，用于追踪指派、接单、拒单、取货、异常和送达过程。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("delivery_event")
public class DeliveryEvent implements IdentifiableEntity {
    /** 事件主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 关联订单 ID。 */
    private Long orderId;
    /** 事件发生时的骑手 ID，可为空。 */
    private Long riderId;
    /** 事件类型。 */
    private String eventType;
    /** 拒单、异常等事件的补充说明。 */
    private String reason;
    /** 操作者类型：ADMIN、RIDER、SYSTEM。 */
    private String operatorType;
    /** 操作者 ID，系统事件可为空。 */
    private Long operatorId;
    /** 事件发生时间。 */
    private LocalDateTime createTime;
}
