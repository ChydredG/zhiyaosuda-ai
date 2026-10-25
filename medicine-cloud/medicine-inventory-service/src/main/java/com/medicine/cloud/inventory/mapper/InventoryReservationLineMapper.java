package com.medicine.cloud.inventory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.cloud.inventory.entity.InventoryReservationLineEntity;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface InventoryReservationLineMapper extends BaseMapper<InventoryReservationLineEntity> {
    @Select("SELECT * FROM inventory_reservation_line WHERE reservation_no=#{reservationNo} ORDER BY id")
    List<InventoryReservationLineEntity> selectByReservationNo(@Param("reservationNo") String reservationNo);
}
