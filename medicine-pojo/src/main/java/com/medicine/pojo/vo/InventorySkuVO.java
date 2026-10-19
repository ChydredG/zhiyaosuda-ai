package com.medicine.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 管理端库存预警行。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InventorySkuVO {
    private Long skuId;
    private String skuCode;
    private Long spuId;
    private String drugName;
    private String specification;
    private Integer stockQuantity;
    private Integer lockedQuantity;
    private Integer availableQuantity;
    private Integer warningThreshold;
    private Integer status;
}
