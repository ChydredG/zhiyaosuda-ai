package com.medicine.cloud.delivery.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.cloud.delivery.entity.RiderStateEntity;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface RiderStateMapper extends BaseMapper<RiderStateEntity> {
    @Select("SELECT * FROM rider_state WHERE rider_id=#{riderId} FOR UPDATE")
    RiderStateEntity selectForUpdate(@Param("riderId") Long riderId);

    @Select("SELECT * FROM rider_state ORDER BY rider_id DESC LIMIT #{limit} OFFSET #{offset}")
    List<RiderStateEntity> selectPage(@Param("offset") int offset, @Param("limit") int limit);

    @Select("SELECT COUNT(*) FROM rider_state")
    long countAll();

    @Update("UPDATE rider_state SET name=#{name},phone=#{phone},status=#{status} WHERE rider_id=#{riderId}")
    int updateAccount(@Param("riderId") Long riderId, @Param("name") String name,
                      @Param("phone") String phone, @Param("status") int status);

    @Update("UPDATE rider_state SET status=0,work_status='OFFLINE' WHERE rider_id=#{riderId}")
    int disable(@Param("riderId") Long riderId);

    @Update("UPDATE rider_state SET work_status=#{workStatus} WHERE rider_id=#{riderId} AND status=1")
    int updateWorkStatus(@Param("riderId") Long riderId, @Param("workStatus") String workStatus);

    @Select("SELECT COUNT(*) FROM rider_state WHERE status=1 AND work_status=#{workStatus}")
    long countByWorkStatus(@Param("workStatus") String workStatus);
}
