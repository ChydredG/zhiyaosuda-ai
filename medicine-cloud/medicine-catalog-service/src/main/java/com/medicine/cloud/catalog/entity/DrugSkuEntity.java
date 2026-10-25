package com.medicine.cloud.catalog.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("drug_sku_base")
public class DrugSkuEntity {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private Long spuId;
    private String skuCode;
    private String barcode;
    private String specification;
    private String packageUnit;
    private BigDecimal salePrice;
    private BigDecimal marketPrice;
    private Integer minPurchaseQuantity;
    private Integer maxPurchaseQuantity;
    private Integer status;
    private Integer sort;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer deleted;
    private Integer version;
}
