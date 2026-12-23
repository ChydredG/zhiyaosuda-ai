package com.medicine.cloud.catalog.vo;

import lombok.Data;

@Data
public class AiDrugSearchRecord {
    private Long spuId;
    private String genericName;
    private String tradeName;
    private String brandName;
    private String manufacturer;
    private String otcType;
    private String dosageForm;
    private String activeIngredients;
    private String indications;
    private boolean hasAvailableSku;
}
