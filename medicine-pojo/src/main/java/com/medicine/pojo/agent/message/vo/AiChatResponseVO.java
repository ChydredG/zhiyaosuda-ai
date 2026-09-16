package com.medicine.pojo.agent.message.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 前端发送一条消息后，Java 返回的完整同步对话结果。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiChatResponseVO {
    /** 本轮请求编号，与前端提交的 requestId 相同。 */
    private String requestId;

    /** 当前会话主键。 */
    private Long conversationId;

    /** 当前会话标题；首轮成功后由 Agent 根据对话内容生成。 */
    private String conversationTitle;

    /** 已通过 Java 校验并成功落库的助手消息。 */
    private AiMessageVO assistantMessage;
}
