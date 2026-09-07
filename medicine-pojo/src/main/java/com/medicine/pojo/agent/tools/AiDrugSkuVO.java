package com.medicine.pojo.agent.tools;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 提供给 AI Agent 的可购买药品规格。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiDrugSkuVO {

    private Long skuId;
    private Long spuId;
    private String specification;
    private String packageUnit;
    private BigDecimal salePrice;
    private BigDecimal marketPrice;
    private Integer availableStock;
    private Integer minPurchaseQuantity;
    private Integer maxPurchaseQuantity;
    private Boolean inStock;
}
