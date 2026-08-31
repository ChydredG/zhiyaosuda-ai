package com.medicine.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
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
@TableName("inventory_stock")
public class InventoryStock implements IdentifiableEntity {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long skuId;
    private String batchNo;
    private LocalDate productionDate;
    private LocalDate expiryDate;
    private Integer availableQuantity;
    private Integer lockedQuantity;
    private Integer warningThreshold;
    @Version
    private Integer version;
    private LocalDateTime updateTime;
}
