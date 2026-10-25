package com.medicine.cloud.delivery.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("rider_state")
public class RiderStateEntity {
    @TableId(value = "rider_id", type = IdType.INPUT)
    private Long riderId;
    private String name;
    private String phone;
    private Integer status;
    private String workStatus;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
