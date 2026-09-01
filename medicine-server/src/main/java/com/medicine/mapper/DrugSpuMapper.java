package com.medicine.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.pojo.entity.DrugSpu;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface DrugSpuMapper extends BaseMapper<DrugSpu> {

    @Select({"<script>",
            "SELECT DISTINCT spu.* FROM drug_spu spu "
            + "INNER JOIN drug_category_relation relation ON relation.spu_id = spu.id "
            + "WHERE relation.category_id IN "
            + "<foreach collection='categoryIds' item='categoryId' open='(' separator=',' close=')'>"
            + "#{categoryId}"
            + "</foreach> "
            + "AND spu.deleted = 0 "
            + "ORDER BY spu.sort ASC, spu.id DESC",
            "</script>"})
    List<DrugSpu> selectByCategoryIds(@Param("categoryIds") List<Long> categoryIds);
}
