package com.medicine.pojo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

/** 管理员执行模拟退款时提交的数据。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderRefundDTO {
    /** 退款原因，会记录在订单快照中。 */
    @NotBlank(message = "请填写退款原因")
    @Size(max = 500, message = "退款原因不能超过 500 个字符")
    private String reason;
}
