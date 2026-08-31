package com.medicine.pojo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InventoryStockDTO {
    private Long skuId;
    private String batchNo;
    private LocalDate productionDate;
    private LocalDate expiryDate;
    private Integer availableQuantity;
    private Integer lockedQuantity;
    private Integer warningThreshold;
    private Integer version;
}
