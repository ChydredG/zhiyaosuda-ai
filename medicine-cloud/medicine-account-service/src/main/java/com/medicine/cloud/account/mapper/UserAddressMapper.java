package com.medicine.cloud.account.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.cloud.account.entity.UserAddressEntity;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface UserAddressMapper extends BaseMapper<UserAddressEntity> {
    @Select("SELECT * FROM user_address WHERE user_id=#{userId} AND deleted=0 "
            + "ORDER BY is_default DESC,update_time DESC,id DESC")
    List<UserAddressEntity> selectByUserId(@Param("userId") Long userId);

    @Select("SELECT * FROM user_address WHERE id=#{addressId} AND user_id=#{userId} AND deleted=0")
    UserAddressEntity selectOwned(@Param("userId") Long userId, @Param("addressId") Long addressId);

    @Select("SELECT COUNT(*) FROM user_address WHERE user_id=#{userId} AND deleted=0")
    long countByUserId(@Param("userId") Long userId);

    @Update("UPDATE user_address SET is_default=0 WHERE user_id=#{userId} AND deleted=0 AND is_default=1")
    int clearDefault(@Param("userId") Long userId);

    @Update("UPDATE user_address SET deleted=1,is_default=0 WHERE id=#{addressId} AND user_id=#{userId} AND deleted=0")
    int softDeleteOwned(@Param("userId") Long userId, @Param("addressId") Long addressId);

    @Select("SELECT id FROM user_address WHERE user_id=#{userId} AND deleted=0 ORDER BY update_time DESC,id DESC LIMIT 1")
    Long selectMostRecentId(@Param("userId") Long userId);

    @Update("UPDATE user_address SET is_default=1 WHERE id=#{addressId}")
    int markDefault(@Param("addressId") Long addressId);
}
