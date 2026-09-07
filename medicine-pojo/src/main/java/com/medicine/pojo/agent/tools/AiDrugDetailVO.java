package com.medicine.pojo.agent.tools;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 提供给 AI Agent 的药品详情。
 *
 * 只包含回答用药问题所需的公开说明书字段，
 * 不暴露删除标记、版本号、排序值等内部管理字段。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiDrugDetailVO {

    private Long spuId;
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
    private String storageCondition;
}
