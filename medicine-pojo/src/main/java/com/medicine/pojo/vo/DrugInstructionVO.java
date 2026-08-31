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
public class DrugInstructionVO {
    private Long id;
    private Long spuId;
    private String versionNo;
    private String indications;
    private String dosage;
    private String contraindications;
    private String adverseReactions;
    private String interactions;
    private String precautions;
    private String specialPopulations;
    private String storage;
    private String fullText;
    private JsonNode structuredContent;
    private Integer effectiveStatus;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
