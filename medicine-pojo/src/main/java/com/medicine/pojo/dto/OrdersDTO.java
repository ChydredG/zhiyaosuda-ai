package com.medicine.pojo.dto;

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
public class OrdersDTO {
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
    /** 支付状态。 */
    private String payStatus;
    /** 支付方式。 */
    private String payMethod;
    /** 支付流水号。 */
    private String paymentNo;
    /** 支付时间。 */
    private LocalDateTime paymentTime;
    /** 退款金额。 */
    private BigDecimal refundAmount;
    /** 退款原因。 */
    private String refundReason;
    /** 退款时间。 */
    private LocalDateTime refundTime;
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
}
