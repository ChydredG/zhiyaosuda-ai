package com.medicine.cloud.delivery.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.cloud.delivery.entity.DeliveryEventEntity;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface DeliveryEventMapper extends BaseMapper<DeliveryEventEntity> {
    @Select("SELECT * FROM delivery_event WHERE order_id=#{orderId} ORDER BY create_time,id")
    List<DeliveryEventEntity> selectByOrderId(@Param("orderId") Long orderId);
}
