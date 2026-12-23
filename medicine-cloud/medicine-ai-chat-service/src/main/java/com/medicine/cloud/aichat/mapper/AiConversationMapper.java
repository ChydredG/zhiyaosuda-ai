package com.medicine.cloud.aichat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.cloud.aichat.entity.AiConversationEntity;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface AiConversationMapper extends BaseMapper<AiConversationEntity> {
    @Select("SELECT * FROM ai_conversation WHERE id=#{id} AND deleted=0 AND status='ACTIVE' FOR UPDATE")
    AiConversationEntity lockActive(@Param("id") Long id);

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

    @Update("UPDATE ai_conversation SET status=#{status},version=version+1,round_until=NULL,context_json=NULL,"
            + "active_request_id=NULL,execution_id=NULL,pending_tasks=NULL WHERE id=#{conversationId} AND user_id=#{userId} AND deleted=0 "
            + "AND (reception_state IS NULL OR reception_state='COMPLETED')")
    int updateStatus(@Param("userId") Long userId, @Param("conversationId") Long conversationId,
                     @Param("status") String status);

    @Update("UPDATE ai_conversation SET status='DELETED',deleted=1,version=version+1,round_until=NULL,context_json=NULL,"
            + "active_request_id=NULL,execution_id=NULL,pending_tasks=NULL WHERE id=#{conversationId} AND user_id=#{userId} AND deleted=0 "
            + "AND (reception_state IS NULL OR reception_state='COMPLETED')")
    int softDeleteOwned(@Param("userId") Long userId, @Param("conversationId") Long conversationId);

    // 单条自动提交的条件更新，不在模型调用期间占用连接或事务。
    @Update("UPDATE ai_conversation SET version=version+1,round_until=DATE_ADD(NOW(3), INTERVAL 6 MINUTE),"
            + "active_request_id=#{requestId},execution_id=#{executionId} "
            + "WHERE id=#{id} AND user_id=#{userId} AND deleted=0 AND status='ACTIVE' AND version=#{version} "
            + "AND (round_until IS NULL OR round_until<=NOW(3))")
    int claim(@Param("id") Long id, @Param("userId") Long userId, @Param("version") int version,
              @Param("requestId") String requestId, @Param("executionId") String executionId);

    @Update("UPDATE ai_conversation SET round_until=NULL,active_request_id=NULL,execution_id=NULL WHERE id=#{id} AND version=#{version}")
    int release(@Param("id") Long id, @Param("version") int version);

    @Update("UPDATE ai_conversation SET version=version+1,round_until=NULL,active_request_id=NULL,execution_id=NULL "
            + "WHERE id=#{id} AND user_id=#{userId} AND deleted=0 AND status='ACTIVE' AND version=#{version} "
            + "AND BINARY active_request_id=BINARY #{requestId} AND execution_id=#{executionId} AND round_until IS NOT NULL")
    int cancel(@Param("id") Long id, @Param("userId") Long userId, @Param("version") int version,
               @Param("requestId") String requestId, @Param("executionId") String executionId);

    @Insert("INSERT INTO ai_cancelled_round(conversation_id,request_id,execution_version,execution_id) "
            + "VALUES(#{id},#{requestId},#{version},#{executionId})")
    int recordCancellation(@Param("id") Long id, @Param("requestId") String requestId,
                           @Param("version") int version, @Param("executionId") String executionId);

    @Select("SELECT execution_version FROM ai_cancelled_round WHERE conversation_id=#{id} AND request_id=#{requestId}")
    Integer cancelledVersion(@Param("id") Long id, @Param("requestId") String requestId);

    @Update("UPDATE ai_conversation SET version=version+1,pending_tasks=#{tasks,jdbcType=VARCHAR} "
            + "WHERE id=#{id} AND user_id=#{userId} AND deleted=0 AND status='ACTIVE' AND version=#{version} "
            + "AND (round_until IS NULL OR round_until<=NOW(3))")
    int dismiss(@Param("id") Long id, @Param("userId") Long userId, @Param("version") int version,
                @Param("tasks") String tasks);

    @Update("UPDATE ai_conversation SET title=CASE WHEN title='新对话' AND #{title} IS NOT NULL THEN #{title} ELSE title END,"
            + "last_message_time=NOW(3),risk_level=#{riskLevel},model_name=#{modelName},version=version+1,round_until=NULL,"
            + "context_json=#{contextJson,jdbcType=VARCHAR},pending_tasks=#{tasks,jdbcType=VARCHAR},"
            + "active_request_id=NULL,execution_id=NULL "
            + "WHERE id=#{conversationId} AND user_id=#{userId} AND deleted=0 AND status='ACTIVE' "
            + "AND version=#{version} AND round_until>NOW(3)")
    int updateAfterRound(@Param("conversationId") Long conversationId,
                         @Param("userId") Long userId, @Param("version") int version,
                         @Param("title") String title,
                         @Param("riskLevel") String riskLevel,
                         @Param("modelName") String modelName, @Param("contextJson") String contextJson,
                         @Param("tasks") String tasks);

    @Select("SELECT COUNT(*) FROM ai_conversation WHERE deleted=0")
    long countActiveRecords();
}
