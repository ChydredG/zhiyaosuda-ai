package com.medicine.pojo.agent.message.client;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Python Agent 对用户问题生成的结构化回答。
 * 该对象既包含前端展示文本，也包含 Java 后端需要复核的风险和药品候选信息。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AgentReply {

    /** Agent 识别出的用户意图，例如 OTC_CONSULTATION、DRUG_SEARCH。 */
    private String intent;

    /** 风险等级，例如 SELF_CARE、CAUTION、HIGH、EMERGENCY。 */
    private String riskLevel;

    /** 最终展示给用户的自然语言回答。 */
    private String answer;

    /** 根据当前对话信息生成的简短会话标题。 */
    private String conversationTitle;

    /** 当前信息不足时，Agent 希望继续向用户确认的问题。 */
    private List<String> missingQuestions;

    /** Agent 给出的平台药品候选；Java 返回前必须再次校验药品是否真实可售。 */
    private List<DrugRecommendation> recommendations;

    /** 是否建议转人工药师、医生或线下医疗机构处理。 */
    private Boolean needHumanHandoff;

    /** 随回答一同展示的安全免责声明。 */
    private String disclaimer;

    /** 生成本次回答所使用的提示词版本，便于审计和排查效果变化。 */
    private String promptVersion;
}
