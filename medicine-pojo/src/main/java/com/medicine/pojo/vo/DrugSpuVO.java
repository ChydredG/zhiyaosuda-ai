package com.medicine.pojo.vo;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DrugSpuVO {
    private Long id;
    private String spuCode;
    private String genericName;
    private String tradeName;
    private Long brandId;
    private Long categoryId;
    private String approvalNumber;
    private String manufacturer;
    private String drugType;
    private String dosageForm;
    private JsonNode activeIngredients;
    private String indicationsSummary;
    private String contraindicationsSummary;
    private String storageCondition;
    private String searchKeywords;
    private String mainImageUrl;
    private JsonNode detailImages;
    private String status;
    private Integer sort;
    private Long salesCount;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer version;
}
