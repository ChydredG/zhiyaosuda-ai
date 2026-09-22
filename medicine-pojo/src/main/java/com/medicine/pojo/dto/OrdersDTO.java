package com.medicine.pojo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 早期通用 CRUD 使用的订单 DTO，目前不作为下单或状态修改入口。
 * 正式业务请使用 OrderCreateDTO、OrderRefundDTO 和 OrderAssignRiderDTO，防止客户端任意改金额和状态。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrdersDTO {
    /** 订单号。 */
    private String orderNo;
    /** 用户 ID。 */
    private Long userId;
    /** 订单状态。 */
    private String status;
    /** 订单来源。 */
    private String orderSource;
    /** 收货人快照。 */
    private String consignee;
    /** 收货手机号快照。 */
    private String phone;
    /** 收货地址快照。 */
    private String addressSnapshot;
    /** 商品金额。 */
    private BigDecimal itemAmount;
    /** 配送费。 */
    private BigDecimal deliveryFee;
    /** 订单总额。 */
    private BigDecimal totalAmount;
    /** 配送单号。 */
    private String deliveryNo;
    /** 配送服务商。 */
    private String deliveryProvider;
    /** 用户备注。 */
    private String userRemark;
    /** 取消原因。 */
    private String cancelReason;
    /** 下单幂等键。 */
    private String idempotencyKey;
    /** 下单时间。 */
    private LocalDateTime orderTime;
    /** 开始备货时间。 */
    private LocalDateTime prepareTime;
    /** 开始配送时间。 */
    private LocalDateTime deliveryTime;
    /** 完成时间。 */
    private LocalDateTime completeTime;
    /** 取消时间。 */
    private LocalDateTime cancelTime;
    /** 乐观锁版本。 */
    private Integer version;
}
