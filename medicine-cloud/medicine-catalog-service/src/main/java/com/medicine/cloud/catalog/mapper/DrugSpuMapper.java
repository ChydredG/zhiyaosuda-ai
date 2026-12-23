package com.medicine.cloud.catalog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.cloud.catalog.entity.DrugSpuEntity;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface DrugSpuMapper extends BaseMapper<DrugSpuEntity> {
    @Select({"<script>",
            "SELECT COUNT(*) FROM drug_spu s WHERE s.status='ON_SALE' AND s.deleted=0",
            "AND (s.generic_name LIKE CONCAT('%',#{keyword},'%') OR COALESCE(s.trade_name,'') LIKE CONCAT('%',#{keyword},'%')",
            "OR COALESCE(s.search_keywords,'') LIKE CONCAT('%',#{keyword},'%'))",
            "<if test='categoryId != null'> AND EXISTS (SELECT 1 FROM drug_category_relation r WHERE r.spu_id=s.id AND r.category_id=#{categoryId})</if>",
            "</script>"})
    long countSearch(@Param("keyword") String keyword, @Param("categoryId") Long categoryId);

    @Select({"<script>",
            "SELECT s.* FROM drug_spu s WHERE s.status='ON_SALE' AND s.deleted=0",
            "AND (s.generic_name LIKE CONCAT('%',#{keyword},'%') OR COALESCE(s.trade_name,'') LIKE CONCAT('%',#{keyword},'%')",
            "OR COALESCE(s.search_keywords,'') LIKE CONCAT('%',#{keyword},'%'))",
            "<if test='categoryId != null'> AND EXISTS (SELECT 1 FROM drug_category_relation r WHERE r.spu_id=s.id AND r.category_id=#{categoryId})</if>",
            "<choose>",
            "<when test='sort == &quot;salesDesc&quot;'> ORDER BY s.sales_count DESC,s.sort,s.id</when>",
            "<when test='sort == &quot;priceAsc&quot;'> ORDER BY (SELECT MIN(k.sale_price) FROM drug_sku_base k WHERE k.spu_id=s.id AND k.status=1 AND k.deleted=0),s.id</when>",
            "<otherwise> ORDER BY s.sort,s.id</otherwise>",
            "</choose>",
            "LIMIT #{limit} OFFSET #{offset}",
            "</script>"})
    List<DrugSpuEntity> selectSearchPage(@Param("keyword") String keyword,
                                         @Param("categoryId") Long categoryId,
                                         @Param("sort") String sort,
                                         @Param("offset") int offset,
                                         @Param("limit") int limit);

    @Select("SELECT * FROM drug_spu WHERE status='ON_SALE' AND deleted=0 AND otc_type IN ('OTC_A','OTC_B') "
            + "AND (generic_name LIKE CONCAT('%',#{keyword},'%') OR trade_name LIKE CONCAT('%',#{keyword},'%') "
            + "OR search_keywords LIKE CONCAT('%',#{keyword},'%')) ORDER BY sort,id LIMIT #{limit}")
    List<DrugSpuEntity> selectOtc(@Param("keyword") String keyword, @Param("limit") int limit);

    @Select("SELECT * FROM drug_spu WHERE id=#{id} AND status='ON_SALE' AND deleted=0")
    DrugSpuEntity selectOnSaleById(@Param("id") Long id);

    @Select("SELECT * FROM drug_spu WHERE id=#{id} AND deleted=0")
    DrugSpuEntity selectActiveById(@Param("id") Long id);

    @Select("SELECT * FROM drug_spu WHERE deleted=0 ORDER BY id DESC LIMIT #{limit} OFFSET #{offset}")
    List<DrugSpuEntity> selectAdminPage(@Param("offset") int offset, @Param("limit") int limit);

    @Select("SELECT COUNT(*) FROM drug_spu WHERE deleted=0")
    long countAdmin();

    @Select("SELECT s.* FROM drug_spu s JOIN drug_category_relation r ON r.spu_id=s.id "
            + "WHERE r.category_id=#{categoryId} AND s.deleted=0 ORDER BY s.id DESC")
    List<DrugSpuEntity> selectByCategoryId(@Param("categoryId") Long categoryId);

    @Update("UPDATE drug_spu SET deleted=1,status='OFF_SALE' WHERE id=#{id} AND deleted=0")
    int softDelete(@Param("id") Long id);

    @Select("SELECT COUNT(*) FROM drug_spu WHERE status='ON_SALE' AND deleted=0")
    long countOnSale();
}
