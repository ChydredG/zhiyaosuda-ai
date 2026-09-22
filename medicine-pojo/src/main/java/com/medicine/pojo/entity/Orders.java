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

/**
 * 订单主表实体。
 * 金额、地址和骑手信息均保存下单时快照，避免基础资料变化影响历史订单。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("orders")
public class Orders implements IdentifiableEntity {

    /** 数据库主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 展示给用户和管理员的唯一订单号。 */
    private String orderNo;
    /** 下单用户 ID，用户端查询必须校验此字段。 */
    private Long userId;
    /** PENDING_PROCESSING、PREPARING、DELIVERING、COMPLETED 或 REFUNDED。 */
    private String status;
    /** 下单来源，当前购物车下单固定为 CART。 */
    private String orderSource;
    /** 支付状态：UNPAID、PAID 或 REFUNDED。 */
    private String payStatus;
    /** 支付方式；当前演示流程固定为 MOCK。 */
    private String payMethod;
    /** 收货人姓名快照。 */
    private String consignee;
    /** 收货手机号快照。 */
    private String phone;
    /** 省、市、区和详细地址拼接后的快照。 */
    private String addressSnapshot;
    /** 商品小计，不包含配送费。 */
    private BigDecimal itemAmount;
    /** 配送费。 */
    private BigDecimal deliveryFee;
    /** 订单应付总额，即商品小计加配送费。 */
    private BigDecimal totalAmount;
    /** 已支付金额；模拟支付时与订单总额相同。 */
    private BigDecimal paidAmount;
    /** 预留的第三方配送单号，平台骑手模式下可以为空。 */
    private String deliveryNo;
    /** 配送服务商，平台骑手配送时记录“平台骑手”。 */
    private String deliveryProvider;
    /** 当前被指派的骑手 ID。 */
    private Long riderId;
    /** 指派时的骑手姓名快照。 */
    private String riderName;
    /** 指派时的骑手手机号快照。 */
    private String riderPhone;
    /** 管理员完成骑手指派的时间。 */
    private LocalDateTime assignTime;
    /** 用户下单备注。 */
    private String userRemark;
    /** 旧取消流程保留字段。 */
    private String cancelReason;
    /** 已退金额；当前只支持全额模拟退款。 */
    private BigDecimal refundAmount;
    /** 用户或管理员填写的退款原因。 */
    private String refundReason;
    /** 模拟退款完成时间。 */
    private LocalDateTime refundTime;
    /** 客户端生成的下单幂等键，与用户 ID 组成唯一约束。 */
    private String idempotencyKey;
    /** 订单创建时间。 */
    private LocalDateTime orderTime;
    /** 模拟付款完成时间。 */
    private LocalDateTime paymentTime;
    /** 开始备货时间。 */
    private LocalDateTime prepareTime;
    /** 指派骑手并开始配送的时间。 */
    private LocalDateTime deliveryTime;
    /** 配送完成时间。 */
    private LocalDateTime completeTime;
    /** 旧取消流程保留时间字段。 */
    private LocalDateTime cancelTime;
    /** MyBatis-Plus 乐观锁版本号。 */
    @Version
    private Integer version;
    /** 最近一次更新时间。 */
    private LocalDateTime updateTime;
}
