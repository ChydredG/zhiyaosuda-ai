package com.medicine.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** 返回管理端的骑手展示模型，不暴露持久化操作能力。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RiderVO {
    /** 骑手主键。 */
    private Long id;
    /** 骑手业务编号。 */
    private String riderNo;
    /** 骑手姓名。 */
    private String name;
    /** 骑手手机号。 */
    private String phone;
    /** 当前接单状态。 */
    private String status;
    /** 创建时间。 */
    private LocalDateTime createTime;
    /** 最近更新时间。 */
    private LocalDateTime updateTime;
}
