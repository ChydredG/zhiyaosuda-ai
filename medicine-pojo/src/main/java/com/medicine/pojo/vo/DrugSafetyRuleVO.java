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
public class DrugSafetyRuleVO {
    private Long id;
    private String ruleCode;
    private String ruleName;
    private String ruleType;
    private Long spuId;
    private JsonNode conditionJson;
    private String actionLevel;
    private String messageTemplate;
    private Integer priority;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
