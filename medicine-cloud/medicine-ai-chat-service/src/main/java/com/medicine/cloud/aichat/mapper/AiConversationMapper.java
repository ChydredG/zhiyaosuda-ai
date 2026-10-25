package com.medicine.cloud.aichat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.cloud.aichat.entity.AiConversationEntity;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface AiConversationMapper extends BaseMapper<AiConversationEntity> {
    @Select("SELECT * FROM ai_conversation WHERE id=#{conversationId} AND user_id=#{userId} AND deleted=0")
    AiConversationEntity selectOwned(@Param("userId") Long userId,
                                     @Param("conversationId") Long conversationId);

    @Select("SELECT COUNT(*) FROM ai_conversation WHERE user_id=#{userId} AND status IN ('ACTIVE','CLOSED') AND deleted=0")
    long countByUserId(@Param("userId") Long userId);

    @Select("SELECT * FROM ai_conversation WHERE user_id=#{userId} AND status IN ('ACTIVE','CLOSED') AND deleted=0 "
            + "ORDER BY last_message_time DESC,id DESC LIMIT #{limit} OFFSET #{offset}")
    List<AiConversationEntity> selectPage(@Param("userId") Long userId,
                                          @Param("offset") int offset,
                                          @Param("limit") int limit);

    @Update("UPDATE ai_conversation SET status=#{status} WHERE id=#{conversationId} AND user_id=#{userId} AND deleted=0")
    int updateStatus(@Param("userId") Long userId, @Param("conversationId") Long conversationId,
                     @Param("status") String status);

    @Update("UPDATE ai_conversation SET status='DELETED',deleted=1 WHERE id=#{conversationId} AND user_id=#{userId} AND deleted=0")
    int softDeleteOwned(@Param("userId") Long userId, @Param("conversationId") Long conversationId);

    @Update("UPDATE ai_conversation SET title=CASE WHEN title='新对话' AND #{title} IS NOT NULL THEN #{title} ELSE title END,"
            + "last_message_time=NOW(3),risk_level=#{riskLevel},model_name=#{modelName},version=version+1 WHERE id=#{conversationId}")
    int updateAfterRound(@Param("conversationId") Long conversationId,
                         @Param("title") String title,
                         @Param("riskLevel") String riskLevel,
                         @Param("modelName") String modelName);

    @Select("SELECT COUNT(*) FROM ai_conversation WHERE deleted=0")
    long countActiveRecords();
}
