package com.medicine.pojo.agent.message.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** 返回给用户端的 AI 会话展示对象，不包含数据库操作能力和用户 ID。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiConversationVO {
    /** ai_conversation 表主键，前端后续接口将它作为 conversationId。 */
    private Long id;

    /** 用于展示、日志检索或客服排查的业务会话号。 */
    private String conversationNo;

    /** 会话展示标题。 */
    private String title;

    /** 会话状态：ACTIVE、CLOSED 或 DELETED。 */
    private String status;

    /** 当前会话的风险等级快照。 */
    private String riskLevel;

    /** 最近一次回答使用的 Agent 模式或模型名称。 */
    private String modelName;

    /** 最近消息时间，用于列表排序和展示。 */
    private LocalDateTime lastMessageTime;

    /** 会话创建时间。 */
    private LocalDateTime createTime;

    /** 会话最近更新时间。 */
    private LocalDateTime updateTime;
}
