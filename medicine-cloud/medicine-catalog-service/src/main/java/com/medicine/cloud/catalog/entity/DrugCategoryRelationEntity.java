package com.medicine.cloud.catalog.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("drug_category_relation")
public class DrugCategoryRelationEntity {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private Long spuId;
    private Long categoryId;
    private LocalDateTime createTime;
}
