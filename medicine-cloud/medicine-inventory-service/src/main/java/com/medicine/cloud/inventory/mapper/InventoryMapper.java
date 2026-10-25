package com.medicine.cloud.inventory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.cloud.inventory.entity.InventoryEntity;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface InventoryMapper extends BaseMapper<InventoryEntity> {
    @Update("UPDATE inventory SET locked_quantity=locked_quantity+#{quantity},version=version+1 "
            + "WHERE sku_id=#{skuId} AND status=1 AND stock_quantity-locked_quantity>=#{quantity}")
    int reserve(@Param("skuId") Long skuId, @Param("quantity") int quantity);

    @Update("UPDATE inventory SET stock_quantity=stock_quantity-#{quantity},locked_quantity=locked_quantity-#{quantity},version=version+1 "
            + "WHERE sku_id=#{skuId} AND locked_quantity>=#{quantity}")
    int confirm(@Param("skuId") Long skuId, @Param("quantity") int quantity);

    @Update("UPDATE inventory SET locked_quantity=locked_quantity-#{quantity},version=version+1 "
            + "WHERE sku_id=#{skuId} AND locked_quantity>=#{quantity}")
    int release(@Param("skuId") Long skuId, @Param("quantity") int quantity);

    @Update("UPDATE inventory SET stock_quantity=stock_quantity+#{quantity},version=version+1 WHERE sku_id=#{skuId}")
    int restore(@Param("skuId") Long skuId, @Param("quantity") int quantity);

    @Update("UPDATE inventory SET stock_quantity=stock_quantity-#{quantity},version=version+1 "
            + "WHERE sku_id=#{skuId} AND stock_quantity-locked_quantity>=#{quantity}")
    int decreaseAvailable(@Param("skuId") Long skuId, @Param("quantity") int quantity);

    @Select("SELECT * FROM inventory WHERE status=1 AND stock_quantity-locked_quantity<=warning_threshold "
            + "ORDER BY stock_quantity-locked_quantity,sku_id LIMIT #{limit} OFFSET #{offset}")
    List<InventoryEntity> selectLowStockPage(@Param("offset") int offset, @Param("limit") int limit);

    @Select("SELECT COUNT(*) FROM inventory WHERE status=1 AND stock_quantity-locked_quantity<=warning_threshold")
    long countLowStock();

    @Insert("INSERT INTO inventory(sku_id,stock_quantity,locked_quantity,warning_threshold,status) "
            + "VALUES(#{skuId},#{stock},0,#{warningThreshold},1) "
            + "ON DUPLICATE KEY UPDATE warning_threshold=VALUES(warning_threshold),status=1")
    int initialize(@Param("skuId") Long skuId, @Param("stock") int stock,
                   @Param("warningThreshold") int warningThreshold);
}
