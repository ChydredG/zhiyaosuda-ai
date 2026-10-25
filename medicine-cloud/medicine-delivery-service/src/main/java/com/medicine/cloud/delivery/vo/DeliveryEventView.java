package com.medicine.cloud.delivery.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DeliveryEventView {
    private Long id;
    private Long orderId;
    private Long riderId;
    private String eventType;
    private String reason;
    private String operatorType;
    private Long operatorId;
    private LocalDateTime createTime;
}
