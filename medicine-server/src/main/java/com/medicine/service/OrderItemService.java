package com.medicine.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.medicine.pojo.entity.OrderItem;

/** 订单明细只读查询服务；明细写入统一由 OrdersService 在下单事务中完成。 */
public interface OrderItemService extends IService<OrderItem> {
}
