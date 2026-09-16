package com.medicine.pojo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/** 用户从购物车确认订单时提交的数据。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderSubmitDTO {
    /** 当前用户选择的收货地址 ID。 */
    @NotNull(message = "请选择收货地址")
    private Long addressId;
    /** 用户订单备注。 */
    @Size(max = 500, message = "订单备注不能超过 500 个字符")
    private String remark;
    /** 客户端为本次提交生成的唯一键，用于避免重复下单。 */
    @NotBlank(message = "缺少下单幂等键")
    @Size(max = 100, message = "下单幂等键不能超过 100 个字符")
    private String idempotencyKey;
}
