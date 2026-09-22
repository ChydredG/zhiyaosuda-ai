package com.medicine.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** 返回给管理端或骑手端的骑手公开信息。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RiderVO {
    /** 骑手 ID。 */
    private Long id;
    /** 骑手姓名。 */
    private String name;
    /** 骑手手机号。 */
    private String phone;
    /** 头像地址。 */
    private String avatarUrl;
    /** 当前工作状态。 */
    private String workStatus;
    /** 账号状态。 */
    private Integer status;
    /** 最后登录时间。 */
    private LocalDateTime lastLoginTime;
    /** 创建时间。 */
    private LocalDateTime createTime;
    /** 更新时间。 */
    private LocalDateTime updateTime;
}
