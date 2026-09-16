package com.medicine.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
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
@TableName("orders")
public class Orders implements IdentifiableEntity {

    @TableId(type = IdType.AUTO)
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
    /** 支付状态：PAID、REFUNDED。当前演示流程下单即支付成功。 */
    private String payStatus;
    /** 支付方式，当前固定为 MOCK。 */
    private String payMethod;
    /** 模拟支付流水号。 */
    private String paymentNo;
    /** 模拟支付完成时间。 */
    private LocalDateTime paymentTime;
    /** 已退款金额。 */
    private BigDecimal refundAmount;
    /** 退款原因。 */
    private String refundReason;
    /** 退款完成时间。 */
    private LocalDateTime refundTime;
    private String deliveryNo;
    private String deliveryProvider;
    /** 当前被指派的骑手 ID。 */
    private Long riderId;
    /** 独立配送状态：WAITING_ACCEPT、WAITING_PICKUP、DELIVERING、COMPLETED、EXCEPTION。 */
    private String deliveryStatus;
    /** 骑手被指派的时间。 */
    private LocalDateTime riderAssignedTime;
    /** 骑手确认取货的时间。 */
    private LocalDateTime pickupTime;
    /** 骑手上报的配送异常原因。 */
    private String deliveryExceptionReason;
    private String userRemark;
    private String cancelReason;
    private String idempotencyKey;
    private LocalDateTime orderTime;
    private LocalDateTime prepareTime;
    private LocalDateTime deliveryTime;
    private LocalDateTime completeTime;
    private LocalDateTime cancelTime;
    @Version
    private Integer version;
    private LocalDateTime updateTime;
}
