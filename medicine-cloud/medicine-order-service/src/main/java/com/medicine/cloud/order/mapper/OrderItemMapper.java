package com.medicine.cloud.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.cloud.order.entity.OrderItemEntity;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface OrderItemMapper extends BaseMapper<OrderItemEntity> {
    @Select("SELECT * FROM order_item WHERE order_id=#{orderId} ORDER BY id")
    List<OrderItemEntity> selectByOrderId(@Param("orderId") Long orderId);
}
