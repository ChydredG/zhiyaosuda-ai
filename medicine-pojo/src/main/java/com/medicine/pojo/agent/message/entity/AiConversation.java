package com.medicine.pojo.agent.message.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.medicine.pojo.entity.IdentifiableEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** AI 会话数据库实体，对应 ai_conversation 表。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("ai_conversation")
public class AiConversation implements IdentifiableEntity {

    /** 数据库自增主键，消息表通过 conversation_id 关联该字段。 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 对外展示和日志检索使用的唯一业务会话号。 */
    private String conversationNo;

    /** 会话所属的平台用户 ID，由登录上下文确定。 */
    private Long userId;

    /** 会话标题；用户未填写时可由后端生成默认标题。 */
    private String title;

    /** 会话状态：ACTIVE、CLOSED 或 DELETED。 */
    private String status;

    /** 会话处理过程中出现的风险等级快照。 */
    private String riskLevel;

    /** 最近一次回答使用的 Agent 模式或模型名称快照。 */
    private String modelName;

    /** 最近一条成功保存消息的时间，用于会话列表排序。 */
    private LocalDateTime lastMessageTime;

    /** 会话创建时间。 */
    private LocalDateTime createTime;

    /** 会话最近更新时间。 */
    private LocalDateTime updateTime;
}
