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
public class UserHealthProfileVO {
    private Long id;
    private Long userId;
    private Short birthYear;
    private Integer gender;
    private String pregnancyStatus;
    private JsonNode allergyIngredients;
    private JsonNode chronicDiseases;
    private JsonNode currentMedications;
    private String otherNotes;
    private Integer allowAiUse;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer version;
}
