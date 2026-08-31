package com.medicine.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserAddressVO {
    private Long id;
    private Long userId;
    private String consignee;
    private String phone;
    private String provinceName;
    private String cityName;
    private String districtName;
    private String detail;
    private BigDecimal longitude;
    private BigDecimal latitude;
    private String label;
    private Integer isDefault;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
