package com.medicine.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.pojo.entity.Orders;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Mapper
public interface OrdersMapper extends BaseMapper<Orders> {
    /** 对订单行加排他锁，串行化指派、配送状态和退款操作。 */
    @Select("SELECT * FROM orders WHERE id = #{orderId} FOR UPDATE")
    Orders selectByIdForUpdate(@Param("orderId") Long orderId);

    @Select("SELECT COALESCE(SUM(total_amount), 0) FROM orders WHERE order_time >= #{startTime} AND pay_status = 'PAID'")
    BigDecimal sumPaidAmountSince(@Param("startTime") LocalDateTime startTime);
}
