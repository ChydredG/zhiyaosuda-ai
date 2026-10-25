package com.medicine.cloud.delivery.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.cloud.delivery.entity.DeliveryTaskEntity;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface DeliveryTaskMapper extends BaseMapper<DeliveryTaskEntity> {
    @Select("SELECT * FROM delivery_task WHERE order_id=#{orderId}")
    DeliveryTaskEntity selectByOrderId(@Param("orderId") Long orderId);

    @Select("SELECT * FROM delivery_task WHERE order_id=#{orderId} FOR UPDATE")
    DeliveryTaskEntity selectByOrderIdForUpdate(@Param("orderId") Long orderId);

    @Select("SELECT * FROM delivery_task WHERE order_id=#{orderId} AND rider_id=#{riderId} FOR UPDATE")
    DeliveryTaskEntity selectOwnedForUpdate(@Param("riderId") Long riderId, @Param("orderId") Long orderId);

    @Select({"<script>",
            "SELECT * FROM delivery_task WHERE rider_id=#{riderId}",
            "<choose>",
            "<when test='active'> AND delivery_status IN ('WAITING_ACCEPT','WAITING_PICKUP','DELIVERING','EXCEPTION')</when>",
            "<otherwise> AND delivery_status=#{status}</otherwise>",
            "</choose>",
            "ORDER BY assigned_time DESC",
            "</script>"})
    List<DeliveryTaskEntity> selectRiderTasks(@Param("riderId") Long riderId,
                                              @Param("status") String status,
                                              @Param("active") boolean active);

    @Update("UPDATE delivery_task SET rider_id=#{riderId},delivery_status='WAITING_ACCEPT',exception_reason=NULL,"
            + "assigned_time=NOW(3),version=version+1 WHERE order_id=#{orderId}")
    int reassign(@Param("orderId") Long orderId, @Param("riderId") Long riderId);

    @Update("UPDATE delivery_task SET rider_id=NULL,delivery_status='REJECTED',exception_reason=#{reason},"
            + "version=version+1 WHERE order_id=#{orderId}")
    int reject(@Param("orderId") Long orderId, @Param("reason") String reason);

    @Update("UPDATE delivery_task SET delivery_status=#{target},version=version+1 WHERE order_id=#{orderId}")
    int transition(@Param("orderId") Long orderId, @Param("target") String target);

    @Update("UPDATE delivery_task SET pickup_time=NOW(3) WHERE order_id=#{orderId}")
    int markPickedUp(@Param("orderId") Long orderId);

    @Update("UPDATE delivery_task SET completed_time=NOW(3) WHERE order_id=#{orderId}")
    int markCompleted(@Param("orderId") Long orderId);

    @Update("UPDATE delivery_task SET delivery_status='EXCEPTION',exception_reason=#{reason},version=version+1 "
            + "WHERE order_id=#{orderId}")
    int markException(@Param("orderId") Long orderId, @Param("reason") String reason);

    @Select("SELECT COUNT(*) FROM delivery_task WHERE rider_id=#{riderId} "
            + "AND delivery_status IN ('WAITING_ACCEPT','WAITING_PICKUP','DELIVERING','EXCEPTION')")
    long countActive(@Param("riderId") Long riderId);

    @Select("SELECT COUNT(*) FROM delivery_task WHERE rider_id=#{riderId} AND delivery_status='COMPLETED' "
            + "AND completed_time>=CURRENT_DATE")
    long countCompletedToday(@Param("riderId") Long riderId);

    @Select("SELECT COUNT(*) FROM delivery_task WHERE rider_id=#{riderId} AND delivery_status='EXCEPTION'")
    long countRiderExceptions(@Param("riderId") Long riderId);

    @Select("SELECT COUNT(*) FROM delivery_task WHERE delivery_status='EXCEPTION'")
    long countAllExceptions();
}
