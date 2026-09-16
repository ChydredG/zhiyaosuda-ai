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
    /** 支付状态：PAID、REFUNDED。 */
    private String payStatus;
    /** 支付方式，当前演示流程固定为 MOCK。 */
    private String payMethod;
    /** 模拟支付流水号。 */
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
    /** 当前被指派的骑手 ID。 */
    private Long riderId;
    /** 当前配送状态。 */
    private String deliveryStatus;
    /** 骑手被指派时间。 */
    private LocalDateTime riderAssignedTime;
    /** 骑手确认取货时间。 */
    private LocalDateTime pickupTime;
    /** 配送异常原因。 */
    private String deliveryExceptionReason;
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
