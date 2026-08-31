package com.medicine.pojo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiConversationDTO {
    private String conversationNo;
    private Long userId;
    private String title;
    private String status;
    private String riskLevel;
    private String modelName;
    private Integer useHealthProfile;
    private LocalDateTime lastMessageTime;
}
