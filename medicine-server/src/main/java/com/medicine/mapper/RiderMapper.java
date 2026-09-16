package com.medicine.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.pojo.entity.Rider;
import org.apache.ibatis.annotations.Mapper;

/** 骑手表数据访问接口。 */
@Mapper
public interface RiderMapper extends BaseMapper<Rider> {
}
