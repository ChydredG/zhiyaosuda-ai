package com.medicine.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.pojo.entity.OrderItem;
import org.apache.ibatis.annotations.Mapper;

/** 订单商品快照持久化接口；写操作只应由订单事务调用。 */
@Mapper
public interface OrderItemMapper extends BaseMapper<OrderItem> {
}
