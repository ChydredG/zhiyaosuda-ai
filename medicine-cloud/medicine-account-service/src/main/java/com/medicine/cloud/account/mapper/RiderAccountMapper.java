package com.medicine.cloud.account.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.cloud.account.entity.RiderAccountEntity;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

public interface RiderAccountMapper extends BaseMapper<RiderAccountEntity> {
    @Select("SELECT * FROM rider_account WHERE phone=#{phone} AND deleted=0 LIMIT 1")
    RiderAccountEntity selectByPhone(@Param("phone") String phone);

    @Select("SELECT * FROM rider_account WHERE id=#{id} AND deleted=0")
    RiderAccountEntity selectActiveById(@Param("id") Long id);

    @Update("UPDATE rider_account SET last_login_time=NOW(3) WHERE id=#{id}")
    int touchLogin(@Param("id") Long id);

    @Update("UPDATE rider_account SET deleted=1,status=0 WHERE id=#{id} AND deleted=0")
    int softDelete(@Param("id") Long id);

    @Select("SELECT COUNT(*) FROM rider_account WHERE status=1 AND deleted=0")
    long countEnabled();
}
