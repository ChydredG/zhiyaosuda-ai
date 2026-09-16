package com.medicine.pojo.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

/** 骑手拒绝新指派任务时提交的数据。 */
@Data
public class RiderRejectDTO {
    /** 拒单原因，供管理员重新指派时参考。 */
    @NotBlank(message = "请填写拒单原因")
    @Size(max = 500, message = "拒单原因不能超过 500 个字符")
    private String reason;
}
