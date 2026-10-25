package com.medicine.cloud.delivery.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class RiderStateView {
    private Long riderId;
    private String name;
    private String phone;
    private Integer status;
    private String workStatus;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
