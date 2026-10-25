package com.medicine.cloud.catalog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.cloud.catalog.entity.DrugCategoryRelationEntity;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface DrugCategoryRelationMapper extends BaseMapper<DrugCategoryRelationEntity> {
    @Select("SELECT category_id FROM drug_category_relation WHERE spu_id=#{spuId} ORDER BY id")
    List<Long> selectCategoryIds(@Param("spuId") Long spuId);

    @Select("SELECT COUNT(*) FROM drug_category_relation WHERE category_id=#{categoryId}")
    long countByCategoryId(@Param("categoryId") Long categoryId);

    @Delete("DELETE FROM drug_category_relation WHERE spu_id=#{spuId}")
    int deleteBySpuId(@Param("spuId") Long spuId);

    @Select("SELECT * FROM drug_category_relation ORDER BY id DESC LIMIT #{limit} OFFSET #{offset}")
    List<DrugCategoryRelationEntity> selectPage(@Param("offset") int offset, @Param("limit") int limit);

    @Select("SELECT COUNT(*) FROM drug_category_relation")
    long countAll();
}
