package com.medicine.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.pojo.entity.UserAddress;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface UserAddressMapper extends BaseMapper<UserAddress> {
    @Select("SELECT id FROM user_address WHERE user_id = #{userId} AND deleted = 0 FOR UPDATE")
    List<Long> selectIdsForUpdate(@Param("userId") Long userId);
}
