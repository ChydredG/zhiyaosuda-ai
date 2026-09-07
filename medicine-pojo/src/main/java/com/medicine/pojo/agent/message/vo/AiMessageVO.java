package com.medicine.pojo.agent.message.vo;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** 返回给前端的 AI 消息展示对象。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiMessageVO {
    /** 消息数据库主键。 */
    private Long id;

    /** 所属会话主键。 */
    private Long conversationId;

    /** 消息角色；前端主要展示 USER 和 ASSISTANT。 */
    private String role;

    /** 可直接展示的消息文本。 */
    private String content;

    /** 风险等级、追问、药品候选等结构化内容。 */
    private JsonNode structuredContent;

    /** 模型输入 Token 数。 */
    private Integer inputTokens;

    /** 模型输出 Token 数。 */
    private Integer outputTokens;

    /** Agent 处理耗时，单位为毫秒。 */
    private Long latencyMs;

    /** Java 最终安全校验状态。 */
    private String safetyStatus;

    /** 本轮失败错误码，成功时为空。 */
    private String errorCode;

    /** 消息创建时间。 */
    private LocalDateTime createTime;

    /** 本轮请求幂等编号。 */
    private String requestId;
}
