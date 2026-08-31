package com.medicine.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DrugCategoryRelationVO {
    private Long id;
    private Long spuId;
    private Long categoryId;
    private LocalDateTime createTime;
}
