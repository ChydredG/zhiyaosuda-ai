package com.medicine.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrdersVO {
    private Long id;
    private String orderNo;
    private Long userId;
    private String status;
    private String orderSource;
    private String consignee;
    private String phone;
    private String addressSnapshot;
    private BigDecimal itemAmount;
    private BigDecimal deliveryFee;
    private BigDecimal totalAmount;
    private String deliveryNo;
    private String deliveryProvider;
    private String userRemark;
    private String cancelReason;
    private String idempotencyKey;
    private LocalDateTime orderTime;
    private LocalDateTime prepareTime;
    private LocalDateTime deliveryTime;
    private LocalDateTime completeTime;
    private LocalDateTime cancelTime;
    private Integer version;
    private LocalDateTime updateTime;
}
