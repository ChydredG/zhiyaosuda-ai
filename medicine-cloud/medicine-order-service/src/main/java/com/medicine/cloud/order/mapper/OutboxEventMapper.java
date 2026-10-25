package com.medicine.cloud.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.cloud.order.entity.OutboxEventEntity;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

public interface OutboxEventMapper extends BaseMapper<OutboxEventEntity> {
    @Select("SELECT * FROM outbox_event WHERE status IN ('NEW','RETRY') "
            + "AND (next_retry_time IS NULL OR next_retry_time<=NOW(3)) ORDER BY id LIMIT #{limit}")
    List<OutboxEventEntity> selectDue(@Param("limit") int limit);

    @Update("UPDATE outbox_event SET status='PUBLISHING',update_time=NOW(3) WHERE id=#{id} "
            + "AND status IN ('NEW','RETRY') AND (next_retry_time IS NULL OR next_retry_time<=NOW(3))")
    int claim(@Param("id") Long id);

    @Update("UPDATE outbox_event SET status='PUBLISHED',published_time=NOW(3),next_retry_time=NULL,"
            + "last_error=NULL,update_time=NOW(3) WHERE id=#{id} AND status='PUBLISHING'")
    int markPublished(@Param("id") Long id);

    @Update("UPDATE outbox_event SET status=#{status},retry_count=retry_count+1,"
            + "next_retry_time=#{nextRetryTime},last_error=#{lastError},update_time=NOW(3) "
            + "WHERE id=#{id} AND status='PUBLISHING'")
    int markFailed(@Param("id") Long id, @Param("status") String status,
                   @Param("nextRetryTime") LocalDateTime nextRetryTime,
                   @Param("lastError") String lastError);

    @Update("UPDATE outbox_event SET status='RETRY',next_retry_time=NOW(3),"
            + "last_error='Recovered stale publisher claim',update_time=NOW(3) "
            + "WHERE status='PUBLISHING' AND update_time<#{staleBefore}")
    int recoverStaleClaims(@Param("staleBefore") LocalDateTime staleBefore);
}
