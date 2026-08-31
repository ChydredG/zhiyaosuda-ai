package com.medicine.pojo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserAddressDTO {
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
}
