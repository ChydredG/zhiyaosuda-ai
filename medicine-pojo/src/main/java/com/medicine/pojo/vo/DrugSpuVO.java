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
    private String brandName;
    private String approvalNumber;
    private String manufacturer;
    private String otcType;
    private String dosageForm;
    private JsonNode activeIngredients;
    private String indications;
    private String contraindications;
    private String dosage;
    private String adverseReactions;
    private String interactions;
    private String precautions;
    private String specialPopulations;
    private String instructionFullText;
    private String storageCondition;
    private String searchKeywords;
    private String status;
    private Integer sort;
    private Long salesCount;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer version;
}
