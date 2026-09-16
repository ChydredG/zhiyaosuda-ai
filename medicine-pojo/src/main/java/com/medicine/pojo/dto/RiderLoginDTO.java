package com.medicine.pojo.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;

/** 骑手短信验证码登录参数。 */
@Data
public class RiderLoginDTO {
    /** 管理端登记的骑手手机号。 */
    @NotBlank(message = "请输入手机号")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;
    /** 六位短信验证码。 */
    @NotBlank(message = "请输入验证码")
    @Pattern(regexp = "^\\d{6}$", message = "验证码格式不正确")
    private String code;
}
