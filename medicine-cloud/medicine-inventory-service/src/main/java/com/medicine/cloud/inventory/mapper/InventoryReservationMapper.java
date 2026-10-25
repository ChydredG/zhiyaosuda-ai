package com.medicine.cloud.inventory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.cloud.inventory.entity.InventoryReservationEntity;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface InventoryReservationMapper extends BaseMapper<InventoryReservationEntity> {
    @Select("SELECT * FROM inventory_reservation WHERE business_key=#{businessKey} LIMIT 1")
    InventoryReservationEntity selectByBusinessKey(@Param("businessKey") String businessKey);

    @Select("SELECT * FROM inventory_reservation WHERE reservation_no=#{reservationNo} FOR UPDATE")
    InventoryReservationEntity selectForUpdate(@Param("reservationNo") String reservationNo);

    @Select("SELECT reservation_no FROM inventory_reservation WHERE status='RESERVED' "
            + "AND expire_time<=NOW(3) ORDER BY expire_time LIMIT #{limit}")
    List<String> selectExpiredReservationNos(@Param("limit") int limit);

    @Update("UPDATE inventory_reservation SET status='CONFIRMED',confirm_time=NOW(3) WHERE reservation_no=#{reservationNo}")
    int markConfirmed(@Param("reservationNo") String reservationNo);

    @Update("UPDATE inventory_reservation SET status='RELEASED',release_time=NOW(3),reason=#{reason} "
            + "WHERE reservation_no=#{reservationNo}")
    int markReleased(@Param("reservationNo") String reservationNo, @Param("reason") String reason);
}
