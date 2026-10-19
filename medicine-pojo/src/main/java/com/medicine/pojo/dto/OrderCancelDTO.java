package com.medicine.pojo.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

/** 用户取消订单请求。 */
@Data
public class OrderCancelDTO {
    @NotBlank(message = "请填写取消原因")
    @Size(max = 500, message = "取消原因不能超过500个字符")
    private String reason;
}
