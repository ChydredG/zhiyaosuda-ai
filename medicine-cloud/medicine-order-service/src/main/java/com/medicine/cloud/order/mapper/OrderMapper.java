package com.medicine.cloud.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.cloud.order.entity.OrderEntity;
import com.medicine.cloud.contract.order.OrderDigest;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.util.List;

public interface OrderMapper extends BaseMapper<OrderEntity> {
    @Select("SELECT id,RIGHT(order_no,4) AS suffix, status, delivery_status AS delivery, "
            + "pay_status='REFUNDED' AND refund_time IS NOT NULL AS refunded, "
            + "DATE_FORMAT(update_time,'%Y-%m-%d %H:%i:%s') AS updated FROM orders WHERE user_id=#{userId} "
            + "AND (#{orderId,jdbcType=BIGINT} IS NULL OR id=#{orderId,jdbcType=BIGINT}) ORDER BY id DESC LIMIT 20")
    List<OrderDigest> digests(@Param("userId") Long userId, @Param("orderId") Long orderId);

    @Select("SELECT * FROM orders WHERE user_id=#{userId} AND idempotency_key=#{idempotencyKey} LIMIT 1")
    OrderEntity selectByIdempotency(@Param("userId") Long userId,
                                    @Param("idempotencyKey") String idempotencyKey);

    @Select("SELECT * FROM orders WHERE id=#{orderId} AND user_id=#{userId}")
    OrderEntity selectOwned(@Param("userId") Long userId, @Param("orderId") Long orderId);

    @Select("SELECT * FROM orders WHERE id=#{orderId} AND user_id=#{userId} FOR UPDATE")
    OrderEntity selectOwnedForUpdate(@Param("userId") Long userId, @Param("orderId") Long orderId);

    @Select("SELECT * FROM orders WHERE status='INVENTORY_EXCEPTION' ORDER BY update_time LIMIT #{limit}")
    List<OrderEntity> selectInventoryExceptions(@Param("limit") int limit);

    @Select({"<script>",
            "SELECT * FROM orders WHERE user_id=#{userId}",
            "<if test='status != null and status != &quot;&quot;'> AND status=#{status}</if>",
            "ORDER BY order_time DESC,id DESC",
            "</script>"})
    List<OrderEntity> selectUserList(@Param("userId") Long userId, @Param("status") String status);

    @Select({"<script>",
            "SELECT COUNT(*) FROM orders WHERE user_id=#{userId}",
            "<if test='status != null and status != &quot;&quot;'> AND status=#{status}</if>",
            "</script>"})
    long countUserPage(@Param("userId") Long userId, @Param("status") String status);

    @Select({"<script>",
            "SELECT * FROM orders WHERE user_id=#{userId}",
            "<if test='status != null and status != &quot;&quot;'> AND status=#{status}</if>",
            "ORDER BY order_time DESC,id DESC LIMIT #{limit} OFFSET #{offset}",
            "</script>"})
    List<OrderEntity> selectUserPage(@Param("userId") Long userId, @Param("status") String status,
                                     @Param("offset") int offset, @Param("limit") int limit);

    @Select({"<script>",
            "SELECT COUNT(*) FROM orders WHERE 1=1",
            "<if test='status != null and status != &quot;&quot;'> AND status=#{status}</if>",
            "</script>"})
    long countAdminPage(@Param("status") String status);

    @Select({"<script>",
            "SELECT * FROM orders WHERE 1=1",
            "<if test='status != null and status != &quot;&quot;'> AND status=#{status}</if>",
            "ORDER BY order_time DESC,id DESC LIMIT #{limit} OFFSET #{offset}",
            "</script>"})
    List<OrderEntity> selectAdminPage(@Param("status") String status,
                                      @Param("offset") int offset, @Param("limit") int limit);

    @Update("UPDATE orders SET status='PENDING_PROCESSING',pay_status='PAID',payment_no=#{paymentNo},payment_time=NOW(3) "
            + "WHERE id=#{orderId} AND status IN ('INVENTORY_RESERVING','INVENTORY_EXCEPTION')")
    int markPaid(@Param("orderId") Long orderId, @Param("paymentNo") String paymentNo);

    @Update("UPDATE orders SET status='INVENTORY_EXCEPTION',remark=#{reason} WHERE id=#{orderId}")
    int markInventoryException(@Param("orderId") Long orderId, @Param("reason") String reason);

    @Update("UPDATE orders SET status='CANCELLED',cancel_reason=#{reason},cancel_time=NOW(3),"
            + "remark=#{reason},version=version+1 WHERE id=#{orderId} AND status='INVENTORY_EXCEPTION' "
            + "AND pay_status='UNPAID'")
    int markCancelledAfterReservationRelease(@Param("orderId") Long orderId,
                                             @Param("reason") String reason);

    @Update("UPDATE orders SET status='PREPARING',prepare_time=NOW(3),version=version+1 "
            + "WHERE id=#{orderId} AND status='PENDING_PROCESSING'")
    int markPreparing(@Param("orderId") Long orderId);

    @Update("UPDATE orders SET status='CANCELLED',pay_status='REFUNDED',cancel_reason=#{reason},cancel_time=NOW(3),"
            + "refund_amount=total_amount,refund_reason=#{reason},refund_time=NOW(3),version=version+1 WHERE id=#{orderId}")
    int markCancelled(@Param("orderId") Long orderId, @Param("reason") String reason);

    @Update("UPDATE orders SET status='CANCELLED',pay_status='REFUNDED',refund_amount=total_amount,"
            + "refund_reason=#{reason},refund_time=NOW(3),version=version+1 WHERE id=#{orderId}")
    int markRefunded(@Param("orderId") Long orderId, @Param("reason") String reason);

    @Update("UPDATE orders SET status=#{status},delivery_status=#{deliveryStatus},"
            + "rider_id=CASE WHEN #{clearRider}=1 THEN NULL ELSE COALESCE(#{riderId},rider_id) END,"
            + "delivery_exception_reason=#{reason},version=version+1 WHERE id=#{orderId}")
    int updateDeliveryStatus(@Param("orderId") Long orderId, @Param("status") String status,
                             @Param("deliveryStatus") String deliveryStatus,
                             @Param("clearRider") int clearRider, @Param("riderId") Long riderId,
                             @Param("reason") String reason);

    @Select("SELECT COUNT(*) FROM orders WHERE order_time>=CURRENT_DATE")
    long countTodayOrders();

    @Select("SELECT COALESCE(SUM(total_amount),0) FROM orders WHERE order_time>=CURRENT_DATE AND pay_status='PAID'")
    BigDecimal sumTodayPaid();

    @Select("SELECT COUNT(*) FROM orders WHERE status IN ('PENDING_PROCESSING','PREPARING')")
    long countPending();

    @Select("SELECT COUNT(*) FROM orders WHERE status='DELIVERING'")
    long countDelivering();
}
