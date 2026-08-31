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
    @Version
    private Integer version;
    private LocalDateTime updateTime;
}
