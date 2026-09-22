package com.medicine.pojo.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;

/** 管理员为备货中订单指派骑手时的请求参数。 */
@Data
public class OrderAssignRiderDTO {
    /** 要指派的骑手 ID；后端还会校验骑手必须处于 AVAILABLE 状态。 */
    @NotNull(message = "请选择骑手")
    private Long riderId;
}
