package com.medicine.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.pojo.entity.InventoryChange;
import org.apache.ibatis.annotations.Mapper;

/** 库存变更流水持久层。 */
@Mapper
public interface InventoryChangeMapper extends BaseMapper<InventoryChange> {
}
