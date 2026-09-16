package com.medicine.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 骑手账号实体，对应 rider 表，用于登录、接收配送任务和管理工作状态。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("rider")
public class Rider implements IdentifiableEntity {

    /** 骑手主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 骑手姓名。 */
    private String name;
    /** 登录和联系手机号，同一手机号只能绑定一个骑手。 */
    private String phone;
    /** 头像地址。 */
    private String avatarUrl;
    /** 工作状态：AVAILABLE、BUSY、OFFLINE。 */
    private String workStatus;
    /** 账号状态：0 禁用，1 启用。 */
    private Integer status;
    /** 最后登录时间。 */
    private LocalDateTime lastLoginTime;
    /** 创建时间。 */
    private LocalDateTime createTime;
    /** 更新时间。 */
    private LocalDateTime updateTime;
    /** 逻辑删除标记：0 正常，1 删除。 */
    @TableLogic
    private Integer deleted;
}
