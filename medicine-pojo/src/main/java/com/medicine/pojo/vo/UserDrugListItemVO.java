package com.medicine.pojo.vo;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserDrugListItemVO {
    private Long id;
    private String spuCode;
    private String genericName;
    private String tradeName;
    private String brandName;
    private String manufacturer;
    private String otcType;
    private String dosageForm;
    private JsonNode activeIngredients;
    private String indications;
    private Long salesCount;
    private List<Long> categoryIds;
    private UserDrugSkuVO preferredSku;
    private String coverImageUrl;
    private Boolean inStock;
}
