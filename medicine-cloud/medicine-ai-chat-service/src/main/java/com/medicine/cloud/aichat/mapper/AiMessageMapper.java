package com.medicine.cloud.aichat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.cloud.aichat.entity.AiMessageEntity;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface AiMessageMapper extends BaseMapper<AiMessageEntity> {
    @Select({"<script>",
            "SELECT * FROM ai_message WHERE conversation_id=#{conversationId}",
            "<if test='beforeId != null'> AND id &lt; #{beforeId}</if>",
            "ORDER BY id DESC LIMIT #{limit}",
            "</script>"})
    List<AiMessageEntity> selectPage(@Param("conversationId") Long conversationId,
                                     @Param("beforeId") Long beforeId,
                                     @Param("limit") int limit);

    @Select("SELECT * FROM ai_message WHERE conversation_id=#{conversationId} AND request_id=#{requestId} ORDER BY id")
    List<AiMessageEntity> selectRound(@Param("conversationId") Long conversationId,
                                      @Param("requestId") String requestId);

    @Select("SELECT * FROM ai_message WHERE conversation_id=#{conversationId} ORDER BY id DESC LIMIT #{limit}")
    List<AiMessageEntity> selectRecent(@Param("conversationId") Long conversationId,
                                       @Param("limit") int limit);
}
