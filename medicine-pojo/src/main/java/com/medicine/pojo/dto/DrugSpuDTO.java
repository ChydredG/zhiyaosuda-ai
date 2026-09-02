package com.medicine.pojo.dto;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DrugSpuDTO {
    @NotEmpty(message = "请至少选择一个药品分类")
    private List<@NotNull(message = "药品分类不能为空") Long> categoryIds;
    @NotBlank(message = "请输入 SPU 编码")
    private String spuCode;
    @NotBlank(message = "请输入药品通用名")
    private String genericName;
    private String tradeName;
    private String brandName;
    private String approvalNumber;
    @NotBlank(message = "请输入生产企业")
    private String manufacturer;
    @NotBlank(message = "请选择 OTC 类型")
    private String otcType;
    @NotBlank(message = "请选择剂型")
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
    private Integer version;
}
