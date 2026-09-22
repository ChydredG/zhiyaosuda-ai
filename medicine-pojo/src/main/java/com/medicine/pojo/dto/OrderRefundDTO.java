package com.medicine.pojo.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

/** 用户或管理员发起模拟退款时的请求参数。 */
@Data
public class OrderRefundDTO {
    /** 退款原因，会保存到订单售后快照中。 */
    @NotBlank(message = "请填写退款原因")
    @Size(max = 500, message = "退款原因不能超过500个字符")
    private String reason;
}
