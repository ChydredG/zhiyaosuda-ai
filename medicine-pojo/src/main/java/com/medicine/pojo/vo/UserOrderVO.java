package com.medicine.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** 用户订单中心和管理端订单管理共用的完整订单视图。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserOrderVO {
    /** 订单主键。 */
    private Long id;
    /** 对外展示的订单号。 */
    private String orderNo;
    /** 下单用户 ID。 */
    private Long userId;
    /** 订单业务状态。 */
    private String status;
    /** 支付状态。 */
    private String payStatus;
    /** 支付方式。 */
    private String payMethod;
    /** 支付流水号。 */
    private String paymentNo;
    /** 收货人。 */
    private String consignee;
    /** 收货手机号。 */
    private String phone;
    /** 收货地址快照。 */
    private String address;
    /** 商品金额。 */
    private BigDecimal itemAmount;
    /** 配送费。 */
    private BigDecimal deliveryFee;
    /** 订单总金额。 */
    private BigDecimal totalAmount;
    /** 退款金额。 */
    private BigDecimal refundAmount;
    /** 退款原因。 */
    private String refundReason;
    /** 取消原因。 */
    private String cancelReason;
    /** 用户备注。 */
    private String remark;
    /** 当前骑手 ID。 */
    private Long riderId;
    /** 配送状态。 */
    private String deliveryStatus;
    /** 下单时间。 */
    private LocalDateTime orderTime;
    /** 支付时间。 */
    private LocalDateTime paymentTime;
    /** 退款时间。 */
    private LocalDateTime refundTime;
    /** 开始备货时间。 */
    private LocalDateTime prepareTime;
    /** 完成时间。 */
    private LocalDateTime completeTime;
    /** 取消时间。 */
    private LocalDateTime cancelTime;
    /** 商品明细。 */
    private List<UserOrderItemVO> items;
    /** 配送状态变化轨迹。 */
    private List<DeliveryEventVO> deliveryEvents;
}
