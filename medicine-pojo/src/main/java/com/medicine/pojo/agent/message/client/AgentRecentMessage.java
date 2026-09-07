package com.medicine.pojo.agent.message.client;

import lombok.Data;

/**
 * Java 后端传给 Python Agent 的单条历史消息。
 * 只携带模型理解上下文所需的角色和文本，不暴露数据库主键等内部字段。
 */
@Data
public class AgentRecentMessage {
    /** 消息发送方；Python 当前只接受小写的 user 或 assistant。 */
    private String role;

    /** 该轮历史消息的纯文本内容。 */
    private String content;
}
