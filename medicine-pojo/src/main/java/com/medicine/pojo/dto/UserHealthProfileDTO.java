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
public class UserHealthProfileDTO {
    private Long userId;
    private Short birthYear;
    private Integer gender;
    private String pregnancyStatus;
    private JsonNode allergyIngredients;
    private JsonNode chronicDiseases;
    private JsonNode currentMedications;
    private String otherNotes;
    private Integer allowAiUse;
    private Integer version;
}
