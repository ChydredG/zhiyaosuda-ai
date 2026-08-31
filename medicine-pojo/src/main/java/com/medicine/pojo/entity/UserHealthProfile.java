package com.medicine.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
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
@TableName(value = "user_health_profile", autoResultMap = true)
public class UserHealthProfile implements IdentifiableEntity {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Short birthYear;
    private Integer gender;
    private String pregnancyStatus;
    @TableField(typeHandler = JacksonTypeHandler.class)
    private JsonNode allergyIngredients;
    @TableField(typeHandler = JacksonTypeHandler.class)
    private JsonNode chronicDiseases;
    @TableField(typeHandler = JacksonTypeHandler.class)
    private JsonNode currentMedications;
    private String otherNotes;
    private Integer allowAiUse;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @Version
    private Integer version;
}
