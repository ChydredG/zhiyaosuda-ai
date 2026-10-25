package com.medicine.cloud.catalog.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("drug_spu")
public class DrugSpuEntity {
    @TableId(value = "id", type = IdType.AUTO)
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
    private Integer deleted;
    private Integer version;
}
