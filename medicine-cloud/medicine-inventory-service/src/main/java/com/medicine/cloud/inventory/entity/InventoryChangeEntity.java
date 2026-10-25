package com.medicine.cloud.inventory.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("inventory_change")
public class InventoryChangeEntity {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private Long skuId;
    private String changeType;
    private Integer changeQuantity;
    private String businessKey;
    private String operatorType;
    private Long operatorId;
    private String reason;
    private LocalDateTime createTime;
}
