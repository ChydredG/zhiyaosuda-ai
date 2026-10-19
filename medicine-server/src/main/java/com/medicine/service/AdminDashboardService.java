package com.medicine.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.medicine.mapper.AiConversationMapper;
import com.medicine.mapper.DrugSkuMapper;
import com.medicine.mapper.DrugSpuMapper;
import com.medicine.mapper.OrdersMapper;
import com.medicine.mapper.RiderMapper;
import com.medicine.mapper.UserAccountMapper;
import com.medicine.pojo.entity.DrugSku;
import com.medicine.pojo.entity.DrugSpu;
import com.medicine.pojo.entity.Orders;
import com.medicine.pojo.entity.Rider;
import com.medicine.pojo.entity.UserAccount;
import com.medicine.pojo.vo.AdminDashboardVO;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;

/** 汇总管理端工作台所需的实时业务指标。 */
@Service
public class AdminDashboardService {
    private final OrdersMapper ordersMapper;
    private final DrugSpuMapper spuMapper;
    private final DrugSkuMapper skuMapper;
    private final UserAccountMapper userMapper;
    private final AiConversationMapper conversationMapper;
    private final RiderMapper riderMapper;

    public AdminDashboardService(OrdersMapper ordersMapper, DrugSpuMapper spuMapper, DrugSkuMapper skuMapper,
                                 UserAccountMapper userMapper, AiConversationMapper conversationMapper,
                                 RiderMapper riderMapper) {
        this.ordersMapper = ordersMapper;
        this.spuMapper = spuMapper;
        this.skuMapper = skuMapper;
        this.userMapper = userMapper;
        this.conversationMapper = conversationMapper;
        this.riderMapper = riderMapper;
    }

    public AdminDashboardVO overview() {
        java.time.LocalDateTime today = LocalDate.now().atStartOfDay();
        BigDecimal sales = ordersMapper.sumPaidAmountSince(today);
        return AdminDashboardVO.builder()
                .todayOrderCount(countOrders(new QueryWrapper<Orders>().ge("order_time", today)))
                .todaySalesAmount(sales == null ? BigDecimal.ZERO : sales)
                .onSaleDrugCount(value(spuMapper.selectCount(new QueryWrapper<DrugSpu>().eq("status", "ON_SALE"))))
                .lowStockSkuCount(value(skuMapper.selectCount(new QueryWrapper<DrugSku>().eq("status", 1)
                        .apply("stock_quantity - locked_quantity <= warning_threshold"))))
                .pendingOrderCount(countOrders(new QueryWrapper<Orders>().in("status", "PENDING_PROCESSING", "PREPARING")))
                .deliveringOrderCount(countOrders(new QueryWrapper<Orders>().eq("status", "DELIVERING")))
                .exceptionOrderCount(countOrders(new QueryWrapper<Orders>().eq("delivery_status", "EXCEPTION")))
                .userCount(value(userMapper.selectCount(new QueryWrapper<UserAccount>().eq("status", 1))))
                .aiConversationCount(value(conversationMapper.selectCount(null)))
                .availableRiderCount(value(riderMapper.selectCount(new QueryWrapper<Rider>().eq("status", 1).eq("work_status", "AVAILABLE"))))
                .busyRiderCount(value(riderMapper.selectCount(new QueryWrapper<Rider>().eq("status", 1).eq("work_status", "BUSY"))))
                .build();
    }

    private long countOrders(QueryWrapper<Orders> query) {
        return value(ordersMapper.selectCount(query));
    }

    private long value(Long count) {
        return count == null ? 0L : count;
    }
}
