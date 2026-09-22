package com.medicine.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.pojo.entity.DeliveryEvent;
import org.apache.ibatis.annotations.Mapper;

/** 配送事件持久层。 */
@Mapper
public interface DeliveryEventMapper extends BaseMapper<DeliveryEvent> {
}
