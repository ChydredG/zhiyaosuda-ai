package com.medicine.pojo.agent.message.dto;

import lombok.Data;

import javax.validation.constraints.Size;

/** 前端创建 AI 会话时提交的参数。用户 ID、状态和会话号均由 Java 后端生成。 */
@Data
public class AiConversationCreateDTO {

    /** 可选的会话标题；空白时由后端生成默认标题。 */
    @Size(max = 50, message = "会话标题不能超过50个字符")
    private String title;
}
