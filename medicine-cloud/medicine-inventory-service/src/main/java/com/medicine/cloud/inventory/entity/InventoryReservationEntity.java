package com.medicine.cloud.inventory.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("inventory_reservation")
public class InventoryReservationEntity {
    @TableId(value = "reservation_no", type = IdType.INPUT)
    private String reservationNo;
    private String businessKey;
    private String status;
    private LocalDateTime expireTime;
    private LocalDateTime confirmTime;
    private LocalDateTime releaseTime;
    private String reason;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
