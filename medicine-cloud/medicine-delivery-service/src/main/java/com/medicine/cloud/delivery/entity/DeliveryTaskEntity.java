package com.medicine.cloud.delivery.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("delivery_task")
public class DeliveryTaskEntity {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private String orderNo;
    private Long riderId;
    private String deliveryStatus;
    private String receiverName;
    private String receiverPhone;
    private String deliveryAddress;
    private BigDecimal totalAmount;
    private LocalDateTime assignedTime;
    private LocalDateTime pickupTime;
    private LocalDateTime completedTime;
    private String exceptionReason;
    private Integer version;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
