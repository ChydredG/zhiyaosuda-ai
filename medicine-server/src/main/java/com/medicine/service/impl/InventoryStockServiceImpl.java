package com.medicine.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.medicine.mapper.InventoryStockMapper;
import com.medicine.pojo.entity.InventoryStock;
import com.medicine.service.InventoryStockService;
import org.springframework.stereotype.Service;

@Service
public class InventoryStockServiceImpl extends ServiceImpl<InventoryStockMapper, InventoryStock> implements InventoryStockService {
}
