package com.medicine.cloud.delivery.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("delivery_event")
public class DeliveryEventEntity {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private Long riderId;
    private String eventType;
    private String reason;
    private String operatorType;
    private Long operatorId;
    private LocalDateTime createTime;
}
