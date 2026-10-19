package com.medicine.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/** 管理端工作台实时汇总。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminDashboardVO {
    private Long todayOrderCount;
    private BigDecimal todaySalesAmount;
    private Long onSaleDrugCount;
    private Long lowStockSkuCount;
    private Long pendingOrderCount;
    private Long deliveringOrderCount;
    private Long exceptionOrderCount;
    private Long userCount;
    private Long aiConversationCount;
    private Long availableRiderCount;
    private Long busyRiderCount;
}
