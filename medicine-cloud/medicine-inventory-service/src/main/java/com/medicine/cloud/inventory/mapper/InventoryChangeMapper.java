package com.medicine.cloud.inventory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.cloud.inventory.entity.InventoryChangeEntity;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface InventoryChangeMapper extends BaseMapper<InventoryChangeEntity> {
    @Select("SELECT COUNT(*) FROM inventory_change WHERE business_key=#{businessKey}")
    long countByBusinessKey(@Param("businessKey") String businessKey);

    @Select({"<script>",
            "SELECT COUNT(*) FROM inventory_change WHERE 1=1",
            "<if test='skuId != null'> AND sku_id=#{skuId}</if>",
            "<if test='changeType != null and changeType != &quot;&quot;'> AND change_type=#{changeType}</if>",
            "</script>"})
    long countPage(@Param("skuId") Long skuId, @Param("changeType") String changeType);

    @Select({"<script>",
            "SELECT * FROM inventory_change WHERE 1=1",
            "<if test='skuId != null'> AND sku_id=#{skuId}</if>",
            "<if test='changeType != null and changeType != &quot;&quot;'> AND change_type=#{changeType}</if>",
            "ORDER BY create_time DESC,id DESC LIMIT #{limit} OFFSET #{offset}",
            "</script>"})
    List<InventoryChangeEntity> selectPage(@Param("skuId") Long skuId,
                                           @Param("changeType") String changeType,
                                           @Param("offset") int offset,
                                           @Param("limit") int limit);
}
