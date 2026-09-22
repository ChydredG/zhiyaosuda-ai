package com.medicine.pojo.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;

/** 管理员手动切换骑手状态时的请求参数。 */
@Data
public class RiderStatusDTO {
    /** DELIVERING 只能由订单流程设置，因此客户端只能提交另外三种状态。 */
    @NotBlank(message = "请选择骑手状态")
    @Pattern(regexp = "AVAILABLE|OFFLINE|DISABLED", message = "骑手状态不合法")
    private String status;
}
