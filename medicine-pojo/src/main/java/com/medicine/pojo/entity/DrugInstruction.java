package com.medicine.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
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
@TableName(value = "drug_instruction", autoResultMap = true)
public class DrugInstruction implements IdentifiableEntity {

    @TableId(type = IdType.AUTO)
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
    @TableField(typeHandler = JacksonTypeHandler.class)
    private JsonNode structuredContent;
    private Integer effectiveStatus;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
