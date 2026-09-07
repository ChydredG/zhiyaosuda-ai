package com.medicine.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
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

    @Select({"<script>",
            "SELECT spu.id FROM drug_spu spu ",
            "WHERE spu.deleted = 0 AND spu.status = 'ON_SALE' ",
            "AND EXISTS (SELECT 1 FROM drug_sku sku WHERE sku.spu_id = spu.id ",
            "  AND sku.deleted = 0 AND sku.status = 1) ",
            "AND EXISTS (SELECT 1 FROM drug_category_relation active_relation ",
            "  INNER JOIN drug_category active_category ON active_category.id = active_relation.category_id ",
            "  WHERE active_relation.spu_id = spu.id AND active_category.deleted = 0 AND active_category.status = 1) ",
            "<if test='categoryIds != null and !categoryIds.isEmpty()'>",
            "AND EXISTS (SELECT 1 FROM drug_category_relation category_relation ",
            "  WHERE category_relation.spu_id = spu.id AND category_relation.category_id IN ",
            "  <foreach collection='categoryIds' item='categoryId' open='(' separator=',' close=')'>",
            "    #{categoryId}",
            "  </foreach>) ",
            "</if>",
            "<foreach collection='keywordTerms' item='term'>",
            "AND (spu.generic_name LIKE CONCAT('%', #{term}, '%') ",
            "  OR spu.trade_name LIKE CONCAT('%', #{term}, '%') ",
            "  OR spu.brand_name LIKE CONCAT('%', #{term}, '%') ",
            "  OR spu.spu_code LIKE CONCAT('%', #{term}, '%') ",
            "  OR CAST(spu.active_ingredients AS CHAR) LIKE CONCAT('%', #{term}, '%') ",
            "  OR spu.indications LIKE CONCAT('%', #{term}, '%') ",
            "  OR spu.search_keywords LIKE CONCAT('%', #{term}, '%')) ",
            "</foreach>",
            "<choose>",
            "  <when test=\"sort == 'priceAsc'\">",
            "    ORDER BY (SELECT MIN(price_sku.sale_price) FROM drug_sku price_sku ",
            "      WHERE price_sku.spu_id = spu.id AND price_sku.deleted = 0 AND price_sku.status = 1) ASC, spu.id DESC",
            "  </when>",
            "  <when test=\"sort == 'salesDesc'\">ORDER BY spu.sales_count DESC, spu.sort ASC, spu.id DESC</when>",
            "  <otherwise>ORDER BY spu.sort ASC, spu.id DESC</otherwise>",
            "</choose>",
            "</script>"})
    IPage<Long> selectUserCatalogSpuIdPage(Page<Long> page,
                                            @Param("categoryIds") List<Long> categoryIds,
                                            @Param("keywordTerms") List<String> keywordTerms,
                                            @Param("sort") String sort);

    @Select({
            "<script>",
            "SELECT spu.id ",
            "FROM drug_spu spu ",
            "WHERE spu.deleted = 0 ",
            "AND spu.status = 'ON_SALE' ",
            "AND spu.otc_type IN ('OTC_A', 'OTC_B') ",

            // 至少有一个启用且有可用库存的 SKU。
            "AND EXISTS (",
            "  SELECT 1 ",
            "  FROM drug_sku sku ",
            "  WHERE sku.spu_id = spu.id ",
            "    AND sku.deleted = 0 ",
            "    AND sku.status = 1 ",
            "    AND sku.stock_quantity - sku.locked_quantity > 0",
            ") ",

            // 至少属于一个启用分类。
            "AND EXISTS (",
            "  SELECT 1 ",
            "  FROM drug_category_relation relation ",
            "  INNER JOIN drug_category category ",
            "    ON category.id = relation.category_id ",
            "  WHERE relation.spu_id = spu.id ",
            "    AND category.deleted = 0 ",
            "    AND category.status = 1",
            ") ",

            // 每个搜索词都必须至少命中一个允许搜索的字段。
            "<foreach collection='terms' item='term'>",
            "AND (",
            "  spu.generic_name LIKE CONCAT('%', #{term}, '%') ",
            "  OR spu.trade_name LIKE CONCAT('%', #{term}, '%') ",
            "  OR spu.brand_name LIKE CONCAT('%', #{term}, '%') ",
            "  OR CAST(spu.active_ingredients AS CHAR) ",
            "       LIKE CONCAT('%', #{term}, '%') ",
            "  OR spu.indications LIKE CONCAT('%', #{term}, '%') ",
            "  OR spu.search_keywords LIKE CONCAT('%', #{term}, '%')",
            ") ",
            "</foreach>",

            "ORDER BY spu.sort ASC, spu.sales_count DESC, spu.id DESC ",
            "LIMIT #{limit}",
            "</script>"
    })
    List<Long> selectAiSearchSpuIds(
            @Param("terms") List<String> terms,
            @Param("limit") int limit
    );

    /**
     * 查询允许暴露给 AI 的单个药品。
     *
     * 详情接口可能被模型直接调用，因此不能只按主键读取；
     * 必须再次校验上架状态、OTC 类型和启用分类。
     */
    @Select({
            "SELECT spu.* ",
            "FROM drug_spu spu ",
            "WHERE spu.id = #{spuId} ",
            "AND spu.deleted = 0 ",
            "AND spu.status = 'ON_SALE' ",
            "AND spu.otc_type IN ('OTC_A', 'OTC_B') ",
            "AND EXISTS (",
            "  SELECT 1 ",
            "  FROM drug_category_relation relation ",
            "  INNER JOIN drug_category category ",
            "    ON category.id = relation.category_id ",
            "  WHERE relation.spu_id = spu.id ",
            "    AND category.deleted = 0 ",
            "    AND category.status = 1",
            ") ",
            "LIMIT 1"
    })
    DrugSpu selectAiVisibleSpuById(@Param("spuId") Long spuId);
}
