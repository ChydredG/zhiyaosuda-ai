package com.medicine.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InventoryStockVO {
    private Long id;
    private Long skuId;
    private String batchNo;
    private LocalDate productionDate;
    private LocalDate expiryDate;
    private Integer availableQuantity;
    private Integer lockedQuantity;
    private Integer warningThreshold;
    private Integer version;
    private LocalDateTime updateTime;
}
