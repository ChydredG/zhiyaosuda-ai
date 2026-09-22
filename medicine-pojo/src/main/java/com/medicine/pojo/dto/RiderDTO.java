package com.medicine.pojo.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

/** 新增或编辑骑手资料时的请求参数。 */
@Data
public class RiderDTO {
    /** 骑手姓名。 */
    @NotBlank(message = "请输入骑手姓名")
    @Size(max = 50, message = "骑手姓名不能超过50个字符")
    private String name;

    /** 中国大陆 11 位手机号，同一手机号只能绑定一个骑手。 */
    @NotBlank(message = "请输入骑手手机号")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "骑手手机号格式不正确")
    private String phone;
}
