package com.medicine.pojo.agent.message.client;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Python Agent 内部接口返回给 Java 后端的完整响应。
 * Java 应校验请求编号和会话 ID，再保存其中的结构化回答。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AgentRunResponse {
    /** 原样回传的幂等请求编号，必须与 AgentRunRequest.requestId 一致。 */
    private String requestId;

    /** 原样回传的会话主键，必须与 AgentRunRequest.conversationId 一致。 */
    private Long conversationId;

    /** Agent 运行模式，例如 mock 或 openai。 */
    private String mode;

    /** Agent 生成的结构化业务回答。 */
    private AgentReply result;
}
