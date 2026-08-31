package com.medicine.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("drug_category_relation")
public class DrugCategoryRelation implements IdentifiableEntity {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long spuId;
    private Long categoryId;
    private LocalDateTime createTime;
}
