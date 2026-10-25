package com.medicine.cloud.account.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AddressView {
    private Long id;
    private String consignee;
    private String phone;
    private String provinceName;
    private String cityName;
    private String districtName;
    private String detail;
    private String label;
    private Integer isDefault;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
