package com.medicine.pojo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DrugImageDTO {
    private Long spuId;
    private Long skuId;
    private String imageUrl;
    private String imageType;
    private Integer sort;
}
