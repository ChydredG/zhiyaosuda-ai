package com.medicine.pojo.dto;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DrugSafetyRuleDTO {
    private String ruleCode;
    private String ruleName;
    private String ruleType;
    private Long spuId;
    private JsonNode conditionJson;
    private String actionLevel;
    private String messageTemplate;
    private Integer priority;
    private Integer status;
}
