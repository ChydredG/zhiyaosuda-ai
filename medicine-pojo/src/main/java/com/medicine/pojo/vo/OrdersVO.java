package com.medicine.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** 用户端和管理端共用的订单详情展示模型。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrdersVO {
    /** 订单主键。 */
    private Long id;
    /** 对外展示订单号。 */
    private String orderNo;
    /** 下单用户 ID；主要供管理端识别。 */
    private Long userId;
    /** 当前订单业务状态。 */
    private String status;
    /** 订单来源。 */
    private String orderSource;
    /** 当前支付状态。 */
    private String payStatus;
    /** 支付方式，当前为 MOCK。 */
    private String payMethod;
    /** 收货人姓名快照。 */
    private String consignee;
    /** 收货手机号快照。 */
    private String phone;
    /** 完整收货地址快照。 */
    private String addressSnapshot;
    /** 商品金额。 */
    private BigDecimal itemAmount;
    /** 配送费。 */
    private BigDecimal deliveryFee;
    /** 订单总额。 */
    private BigDecimal totalAmount;
    /** 实付金额。 */
    private BigDecimal paidAmount;
    /** 第三方配送单号预留字段。 */
    private String deliveryNo;
    /** 配送服务商。 */
    private String deliveryProvider;
    /** 当前骑手 ID。 */
    private Long riderId;
    /** 骑手姓名快照。 */
    private String riderName;
    /** 骑手手机号快照。 */
    private String riderPhone;
    /** 骑手指派时间。 */
    private LocalDateTime assignTime;
    /** 用户备注。 */
    private String userRemark;
    /** 旧取消流程原因。 */
    private String cancelReason;
    /** 已退款金额。 */
    private BigDecimal refundAmount;
    /** 退款原因。 */
    private String refundReason;
    /** 退款完成时间。 */
    private LocalDateTime refundTime;
    /** 下单幂等键，主要用于排查重复请求。 */
    private String idempotencyKey;
    /** 下单时间。 */
    private LocalDateTime orderTime;
    /** 模拟付款时间。 */
    private LocalDateTime paymentTime;
    /** 开始备货时间。 */
    private LocalDateTime prepareTime;
    /** 开始配送时间。 */
    private LocalDateTime deliveryTime;
    /** 配送完成时间。 */
    private LocalDateTime completeTime;
    /** 旧取消流程时间。 */
    private LocalDateTime cancelTime;
    /** 乐观锁版本。 */
    private Integer version;
    /** 最近更新时间。 */
    private LocalDateTime updateTime;
    /** 订单商品快照列表。 */
    private List<OrderItemVO> items;
}
