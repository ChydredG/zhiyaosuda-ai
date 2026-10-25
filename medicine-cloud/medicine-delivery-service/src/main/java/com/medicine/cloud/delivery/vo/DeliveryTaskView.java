package com.medicine.cloud.delivery.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class DeliveryTaskView {
    private Long id;
    private Long orderId;
    private String orderNo;
    private Long riderId;
    private String deliveryStatus;
    private String status;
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
    private String consignee;
    private String phone;
    private String address;
    private BigDecimal deliveryFee;
    private String storeName;
    private String storeAddress;
    private String expectedTime;
    private Object items;
    private String remark;
    private List<DeliveryEventView> events;
}
