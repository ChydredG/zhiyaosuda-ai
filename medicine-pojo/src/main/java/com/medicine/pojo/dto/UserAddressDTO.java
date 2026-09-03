package com.medicine.pojo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.DecimalMax;
import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;
import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserAddressDTO {
    @NotBlank(message = "请输入收货人")
    @Size(max = 50, message = "收货人不能超过 50 个字符")
    private String consignee;
    @NotBlank(message = "请输入联系电话")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "联系电话格式不正确")
    private String phone;
    @NotBlank(message = "请输入省份")
    @Size(max = 50, message = "省份不能超过 50 个字符")
    private String provinceName;
    @NotBlank(message = "请输入城市")
    @Size(max = 50, message = "城市不能超过 50 个字符")
    private String cityName;
    @NotBlank(message = "请输入区县")
    @Size(max = 50, message = "区县不能超过 50 个字符")
    private String districtName;
    @NotBlank(message = "请输入详细地址")
    @Size(max = 255, message = "详细地址不能超过 255 个字符")
    private String detail;
    @DecimalMin(value = "-180", message = "经度不能小于 -180")
    @DecimalMax(value = "180", message = "经度不能大于 180")
    private BigDecimal longitude;
    @DecimalMin(value = "-90", message = "纬度不能小于 -90")
    @DecimalMax(value = "90", message = "纬度不能大于 90")
    private BigDecimal latitude;
    @Size(max = 30, message = "地址标签不能超过 30 个字符")
    private String label;
    @NotNull(message = "请选择是否设为默认地址")
    @Min(value = 0, message = "默认地址状态不合法")
    @Max(value = 1, message = "默认地址状态不合法")
    private Integer isDefault;
}
