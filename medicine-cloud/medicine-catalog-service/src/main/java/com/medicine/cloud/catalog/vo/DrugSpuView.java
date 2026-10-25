package com.medicine.cloud.catalog.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class DrugSpuView {
    private Long id;
    private String spuCode;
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
    private String instructionFullText;
    private String storageCondition;
    private String searchKeywords;
    private String status;
    private Integer sort;
    private Long salesCount;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer version;
    private List<Long> categoryIds;
    private List<DrugSkuView> skus;
    private List<DrugImageView> images;
    private DrugSkuView preferredSku;
    private Boolean inStock;
    private String coverImageUrl;
}
