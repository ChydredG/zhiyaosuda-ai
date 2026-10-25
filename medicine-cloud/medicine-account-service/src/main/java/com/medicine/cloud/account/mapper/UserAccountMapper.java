package com.medicine.cloud.account.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.cloud.account.entity.UserAccountEntity;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

public interface UserAccountMapper extends BaseMapper<UserAccountEntity> {
    @Select("SELECT * FROM user_account WHERE phone=#{phone} AND deleted=0 LIMIT 1")
    UserAccountEntity selectByPhone(@Param("phone") String phone);

    @Select("SELECT * FROM user_account WHERE id=#{id} AND deleted=0")
    UserAccountEntity selectActiveById(@Param("id") Long id);

    @Select("SELECT * FROM user_account WHERE id=#{id} FOR UPDATE")
    UserAccountEntity selectForUpdate(@Param("id") Long id);

    @Update("UPDATE user_account SET last_login_time=NOW(3) WHERE id=#{id}")
    int touchLogin(@Param("id") Long id);

    @Select("SELECT COUNT(*) FROM user_account WHERE status=1 AND deleted=0")
    long countEnabled();
}
