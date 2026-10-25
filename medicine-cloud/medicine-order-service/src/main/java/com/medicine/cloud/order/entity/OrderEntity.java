package com.medicine.cloud.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("orders")
public class OrderEntity {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private String orderNo;
    private Long userId;
    private String status;
    private String payStatus;
    private String paymentMethod;
    private String paymentNo;
    private LocalDateTime paymentTime;
    private BigDecimal goodsAmount;
    private BigDecimal deliveryFee;
    private BigDecimal totalAmount;
    private String receiverName;
    private String receiverPhone;
    private String deliveryAddress;
    private String idempotencyKey;
    private String inventoryReservationNo;
    private Long riderId;
    private String deliveryStatus;
    private LocalDateTime prepareTime;
    private String cancelReason;
    private LocalDateTime cancelTime;
    private BigDecimal refundAmount;
    private String refundReason;
    private LocalDateTime refundTime;
    private String deliveryExceptionReason;
    private String remark;
    private LocalDateTime orderTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer version;
}
