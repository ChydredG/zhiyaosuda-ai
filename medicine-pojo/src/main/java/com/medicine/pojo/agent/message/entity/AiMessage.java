package com.medicine.pojo.agent.message.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.fasterxml.jackson.databind.JsonNode;
import com.medicine.pojo.entity.IdentifiableEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** AI 消息数据库实体，对应 ai_message 表。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName(value = "ai_message", autoResultMap = true)
public class AiMessage implements IdentifiableEntity {

    /** 数据库自增消息主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属 AI 会话主键，对应 ai_conversation.id。 */
    private Long conversationId;

    /** 消息角色，例如 USER、ASSISTANT、SYSTEM 或 TOOL。 */
    private String role;

    /** 用户或助手可直接展示的文本内容。 */
    private String content;

    /** Agent 的结构化结果，以 JSON 形式保存风险、追问和药品候选等内容。 */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private JsonNode structuredContent;

    /** 本轮模型输入 Token 数；无法取得时可以为空。 */
    private Integer inputTokens;

    /** 本轮模型输出 Token 数；无法取得时可以为空。 */
    private Integer outputTokens;

    /** 本轮 Agent 处理耗时，单位为毫秒。 */
    private Long latencyMs;

    /** Java 最终安全校验状态，例如 PASS、WARN 或 BLOCK。 */
    private String safetyStatus;

    /** 本轮处理失败时记录的受控错误码，成功时为空。 */
    private String errorCode;

    /** 消息写入数据库的时间。 */
    private LocalDateTime createTime;

    /** 本轮请求幂等编号；同一轮 USER 和 ASSISTANT 消息使用相同编号。 */
    private String requestId;
}
