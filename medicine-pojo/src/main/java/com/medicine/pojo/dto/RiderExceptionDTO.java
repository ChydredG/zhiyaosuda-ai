package com.medicine.pojo.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

/** 骑手上报配送异常时提交的数据。 */
@Data
public class RiderExceptionDTO {
    /** 异常原因，供管理端后续处理。 */
    @NotBlank(message = "请输入异常原因")
    @Size(max = 500, message = "异常原因不能超过 500 个字符")
    private String reason;
}
