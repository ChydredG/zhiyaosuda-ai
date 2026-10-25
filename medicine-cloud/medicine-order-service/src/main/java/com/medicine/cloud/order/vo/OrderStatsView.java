package com.medicine.cloud.order.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class OrderStatsView {
    private Long todayOrderCount;
    private BigDecimal todaySalesAmount;
    private Long pendingOrderCount;
    private Long deliveringOrderCount;
}
