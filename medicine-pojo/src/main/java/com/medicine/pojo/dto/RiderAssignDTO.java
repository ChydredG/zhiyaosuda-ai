package com.medicine.pojo.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;

/** 管理员为订单指派骑手时提交的数据。 */
@Data
public class RiderAssignDTO {
    /** 被指派的骑手 ID。 */
    @NotNull(message = "请选择骑手")
    private Long riderId;
}
