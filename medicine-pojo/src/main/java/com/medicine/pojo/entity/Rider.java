package com.medicine.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** 平台骑手实体，保存骑手资料和当前接单状态。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("rider")
public class Rider implements IdentifiableEntity {
    /** 数据库主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 系统生成的唯一骑手业务编号。 */
    private String riderNo;
    /** 骑手姓名。 */
    private String name;
    /** 骑手手机号，同时作为业务唯一字段。 */
    private String phone;
    /** AVAILABLE、DELIVERING、OFFLINE 或 DISABLED。 */
    private String status;
    /** 创建时间。 */
    private LocalDateTime createTime;
    /** 最近更新时间。 */
    private LocalDateTime updateTime;
}
