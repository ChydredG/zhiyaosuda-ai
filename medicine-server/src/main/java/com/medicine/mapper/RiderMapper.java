package com.medicine.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.pojo.entity.Rider;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/** 骑手表数据访问接口。 */
@Mapper
public interface RiderMapper extends BaseMapper<Rider> {
    /** 对骑手行加排他锁，串行化指派与上下线操作。 */
    @Select("SELECT * FROM rider WHERE id = #{riderId} AND deleted = 0 FOR UPDATE")
    Rider selectByIdForUpdate(@Param("riderId") Long riderId);
}
