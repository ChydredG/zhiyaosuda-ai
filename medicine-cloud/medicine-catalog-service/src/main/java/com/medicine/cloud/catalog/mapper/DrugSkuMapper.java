package com.medicine.cloud.catalog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.cloud.catalog.entity.DrugSkuEntity;
import com.medicine.cloud.catalog.vo.SkuSnapshotProjection;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface DrugSkuMapper extends BaseMapper<DrugSkuEntity> {
    @Select("SELECT * FROM drug_sku_base WHERE spu_id=#{spuId} AND status=1 AND deleted=0 ORDER BY sort,id")
    List<DrugSkuEntity> selectSaleableBySpuId(@Param("spuId") Long spuId);

    @Select("SELECT * FROM drug_sku_base WHERE spu_id=#{spuId} AND deleted=0 ORDER BY sort,id")
    List<DrugSkuEntity> selectAdminBySpuId(@Param("spuId") Long spuId);

    @Select("SELECT * FROM drug_sku_base WHERE id=#{id} AND deleted=0")
    DrugSkuEntity selectActiveById(@Param("id") Long id);

    @Select("SELECT * FROM drug_sku_base WHERE deleted=0 ORDER BY id DESC LIMIT #{limit} OFFSET #{offset}")
    List<DrugSkuEntity> selectAdminPage(@Param("offset") int offset, @Param("limit") int limit);

    @Select("SELECT COUNT(*) FROM drug_sku_base WHERE deleted=0")
    long countAdmin();

    @Select("SELECT k.id sku_id,k.spu_id,k.sku_code,k.specification,k.package_unit,k.sale_price,"
            + "k.min_purchase_quantity,k.max_purchase_quantity,k.status,s.status spu_status,s.generic_name,s.trade_name,"
            + "(SELECT i.id FROM drug_image i WHERE i.spu_id=s.id AND (i.sku_id=k.id OR i.sku_id IS NULL) "
            + "ORDER BY CASE WHEN i.sku_id=k.id THEN 0 ELSE 1 END,i.sort,i.id LIMIT 1) image_id "
            + "FROM drug_sku_base k JOIN drug_spu s ON s.id=k.spu_id "
            + "WHERE k.id=#{skuId} AND k.deleted=0 AND s.deleted=0")
    SkuSnapshotProjection selectSnapshot(@Param("skuId") Long skuId);

    @Update("UPDATE drug_sku_base SET deleted=1,status=0 WHERE id=#{id} AND deleted=0")
    int softDelete(@Param("id") Long id);

    @Select("SELECT COUNT(*) FROM drug_sku_base WHERE status=1 AND deleted=0")
    long countActive();
}
