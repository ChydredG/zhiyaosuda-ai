package com.medicine.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.medicine.mapper.OrderItemMapper;
import com.medicine.pojo.entity.OrderItem;
import com.medicine.service.OrderItemService;
import org.springframework.stereotype.Service;

/** 订单明细基础查询实现，不承载独立写入业务。 */
@Service
public class OrderItemServiceImpl extends ServiceImpl<OrderItemMapper, OrderItem> implements OrderItemService {
}
