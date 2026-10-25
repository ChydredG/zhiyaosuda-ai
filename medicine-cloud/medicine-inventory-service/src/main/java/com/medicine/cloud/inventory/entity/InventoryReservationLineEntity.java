package com.medicine.cloud.inventory.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("inventory_reservation_line")
public class InventoryReservationLineEntity {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private String reservationNo;
    private Long skuId;
    private Integer quantity;
}
