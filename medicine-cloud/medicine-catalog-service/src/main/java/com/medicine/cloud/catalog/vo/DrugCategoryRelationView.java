package com.medicine.cloud.catalog.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DrugCategoryRelationView {
    private Long id;
    private Long spuId;
    private Long categoryId;
    private LocalDateTime createTime;
}
