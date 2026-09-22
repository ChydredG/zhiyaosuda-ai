package com.medicine.pojo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Min;
import javax.validation.constraints.Max;

/** 管理端新增或修改骑手时提交的数据。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RiderDTO {
    /** 骑手姓名。 */
    @NotBlank(message = "请输入骑手姓名")
    private String name;
    /** 骑手手机号。 */
    @NotBlank(message = "请输入骑手手机号")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "骑手手机号格式不正确")
    private String phone;
    /** 头像地址。 */
    private String avatarUrl;
    /** 工作状态：AVAILABLE、BUSY、OFFLINE。 */
    @Pattern(regexp = "^(AVAILABLE|BUSY|OFFLINE)$", message = "骑手工作状态不正确")
    private String workStatus;
    /** 账号状态：0 禁用，1 启用。 */
    @Min(value = 0, message = "骑手账号状态不正确")
    @Max(value = 1, message = "骑手账号状态不正确")
    private Integer status;
}
