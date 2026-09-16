package com.medicine.pojo.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;

/** 骑手主动切换接单状态时提交的数据。 */
@Data
public class RiderWorkStatusDTO {
    /** 可主动设置 AVAILABLE 或 OFFLINE，BUSY 由配送任务自动维护。 */
    @NotBlank(message = "请选择工作状态")
    @Pattern(regexp = "^(AVAILABLE|OFFLINE)$", message = "只能切换为可接单或离线")
    private String workStatus;
}
