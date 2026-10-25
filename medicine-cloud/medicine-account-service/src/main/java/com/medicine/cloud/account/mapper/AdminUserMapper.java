package com.medicine.cloud.account.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.cloud.account.entity.AdminUserEntity;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

public interface AdminUserMapper extends BaseMapper<AdminUserEntity> {
    @Select("SELECT * FROM admin_user WHERE username=#{username} AND deleted=0 LIMIT 1")
    AdminUserEntity selectByUsername(@Param("username") String username);

    @Select("SELECT * FROM admin_user WHERE id=#{id} AND deleted=0")
    AdminUserEntity selectActiveById(@Param("id") Long id);

    @Update("UPDATE admin_user SET last_login_time=NOW(3) WHERE id=#{id}")
    int touchLogin(@Param("id") Long id);
}
