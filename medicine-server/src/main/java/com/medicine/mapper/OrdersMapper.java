package com.medicine.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.pojo.entity.Orders;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/** 订单持久化接口。 */
@Mapper
public interface OrdersMapper extends BaseMapper<Orders> {
    /** 锁定订单行，避免退款、指派和完成配送同时修改同一订单。 */
    @Select("SELECT * FROM orders WHERE id = #{orderId} FOR UPDATE")
    Orders selectByIdForUpdate(@Param("orderId") Long orderId);
}
