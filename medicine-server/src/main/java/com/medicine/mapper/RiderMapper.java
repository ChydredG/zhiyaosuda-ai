package com.medicine.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.pojo.entity.Rider;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/** 骑手持久化接口。 */
@Mapper
public interface RiderMapper extends BaseMapper<Rider> {
    /** 锁定骑手行，保证同一名骑手不会被两个订单同时指派。 */
    @Select("SELECT * FROM rider WHERE id = #{riderId} FOR UPDATE")
    Rider selectByIdForUpdate(@Param("riderId") Long riderId);
}
