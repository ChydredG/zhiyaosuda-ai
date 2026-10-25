package com.medicine.cloud.catalog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.cloud.catalog.entity.DrugCategoryEntity;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface DrugCategoryMapper extends BaseMapper<DrugCategoryEntity> {
    @Select("SELECT * FROM drug_category WHERE status=1 AND deleted=0 ORDER BY sort,id")
    List<DrugCategoryEntity> selectEnabled();

    @Select("SELECT * FROM drug_category WHERE deleted=0 ORDER BY sort,id LIMIT #{limit} OFFSET #{offset}")
    List<DrugCategoryEntity> selectAdminPage(@Param("offset") int offset, @Param("limit") int limit);

    @Select("SELECT COUNT(*) FROM drug_category WHERE deleted=0")
    long countAdmin();

    @Select("SELECT * FROM drug_category WHERE id=#{id} AND deleted=0")
    DrugCategoryEntity selectActiveById(@Param("id") Long id);

    @Select("SELECT * FROM drug_category WHERE parent_id=#{parentId} AND deleted=0 ORDER BY sort,id")
    List<DrugCategoryEntity> selectChildren(@Param("parentId") Long parentId);

    @Select("SELECT COUNT(*) FROM drug_category WHERE parent_id=#{parentId} AND deleted=0")
    long countChildren(@Param("parentId") Long parentId);

    @Update("UPDATE drug_category SET deleted=1,status=0 WHERE id=#{id} AND deleted=0")
    int softDelete(@Param("id") Long id);

    @Update("UPDATE drug_category SET status=0 WHERE id=#{id} AND deleted=0")
    int disable(@Param("id") Long id);

    @Select("SELECT c.* FROM drug_category c JOIN drug_category_relation r ON r.category_id=c.id "
            + "WHERE r.spu_id=#{spuId} AND c.status=1 AND c.deleted=0 ORDER BY c.sort,c.id")
    List<DrugCategoryEntity> selectEnabledBySpuId(@Param("spuId") Long spuId);
}
