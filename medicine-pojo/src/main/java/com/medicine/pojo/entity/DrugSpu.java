package com.medicine.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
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
@TableName(value = "drug_spu", autoResultMap = true)
public class DrugSpu implements IdentifiableEntity {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String spuCode;
    private String genericName;
    private String tradeName;
    private Long brandId;
    private Long categoryId;
    private String approvalNumber;
    private String manufacturer;
    private String drugType;
    private String dosageForm;
    @TableField(typeHandler = JacksonTypeHandler.class)
    private JsonNode activeIngredients;
    private String indicationsSummary;
    private String contraindicationsSummary;
    private String storageCondition;
    private String searchKeywords;
    private String mainImageUrl;
    @TableField(typeHandler = JacksonTypeHandler.class)
    private JsonNode detailImages;
    private String status;
    private Integer sort;
    private Long salesCount;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer deleted;
    @Version
    private Integer version;
}
