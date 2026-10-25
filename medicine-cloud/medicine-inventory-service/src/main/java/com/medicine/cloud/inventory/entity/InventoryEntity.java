package com.medicine.cloud.inventory.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("inventory")
public class InventoryEntity {
    @TableId(value = "sku_id", type = IdType.INPUT)
    private Long skuId;
    private Integer stockQuantity;
    private Integer lockedQuantity;
    private Integer warningThreshold;
    private Integer status;
    private Integer version;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
