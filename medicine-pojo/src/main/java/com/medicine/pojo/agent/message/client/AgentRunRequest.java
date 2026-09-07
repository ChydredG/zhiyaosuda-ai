package com.medicine.pojo.agent.message.client;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Java 后端调用 Python Agent 时使用的内部请求对象。
 * 由 Service 使用经过鉴权的会话和数据库历史消息组装，不能直接接收前端 JSON。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AgentRunRequest {
    /** 本轮请求的幂等编号，用于防止重试造成重复消息和重复模型调用。 */
    private String requestId;

    /** ai_conversation 表的主键，用于标识本轮消息所属会话。 */
    private Long conversationId;

    /** 用户本轮新发送的问题，不应在 recentMessages 中重复出现。 */
    private String message;

    /** 按时间正序排列的最近历史消息，帮助 Agent 理解上下文。 */
    private List<AgentRecentMessage> recentMessages;
}
