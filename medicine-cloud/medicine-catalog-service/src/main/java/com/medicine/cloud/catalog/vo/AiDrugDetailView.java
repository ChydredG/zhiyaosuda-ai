package com.medicine.cloud.catalog.vo;

import lombok.Data;

@Data
public class AiDrugDetailView {
    private Long spuId;
    private String genericName;
    private String tradeName;
    private String brandName;
    private String approvalNumber;
    private String manufacturer;
    private String otcType;
    private String dosageForm;
    private String activeIngredients;
    private String indications;
    private String contraindications;
    private String dosage;
    private String adverseReactions;
    private String interactions;
    private String precautions;
    private String specialPopulations;
    private String storageCondition;
}
