package com.medicine.pojo.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/** 用户从购物车确认订单时提交的参数。 */
@Data
public class OrderCreateDTO {
    /** 当前用户拥有的收货地址 ID。 */
    @NotNull(message = "请选择收货地址")
    private Long addressId;

    /** 可选订单备注，最多 500 个字符。 */
    @Size(max = 500, message = "订单备注不能超过500个字符")
    private String userRemark;

    /** 网络重试时复用的唯一键，用于避免重复创建订单。 */
    @NotBlank(message = "缺少下单幂等键")
    @Size(max = 100, message = "下单幂等键不能超过100个字符")
    private String idempotencyKey;
}
