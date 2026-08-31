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
    private String payStatus;
    private String payMethod;
    private String paymentNo;
    private String consignee;
    private String phone;
    private String addressSnapshot;
    private BigDecimal itemAmount;
    private BigDecimal deliveryFee;
    private BigDecimal discountAmount;
    private BigDecimal payableAmount;
    private BigDecimal paidAmount;
    private String deliveryNo;
    private String deliveryProvider;
    private String userRemark;
    private String cancelReason;
    private BigDecimal refundAmount;
    private String refundReason;
    private String idempotencyKey;
    private LocalDateTime orderTime;
    private LocalDateTime expireTime;
    private LocalDateTime paymentTime;
    private LocalDateTime completeTime;
    private LocalDateTime cancelTime;
    private LocalDateTime refundTime;
    @Version
    private Integer version;
    private LocalDateTime updateTime;
}
