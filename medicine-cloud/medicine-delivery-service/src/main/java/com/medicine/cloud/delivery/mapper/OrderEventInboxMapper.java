package com.medicine.cloud.delivery.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;

public interface OrderEventInboxMapper {
    @Insert("INSERT IGNORE INTO order_event_inbox(event_id,event_type,order_id,payload) "
            + "VALUES(#{eventId},#{eventType},#{orderId},CAST(#{payload} AS JSON))")
    int insertIgnore(@Param("eventId") String eventId,
                     @Param("eventType") String eventType,
                     @Param("orderId") Long orderId,
                     @Param("payload") String payload);
}
