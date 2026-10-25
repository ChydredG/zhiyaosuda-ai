package com.medicine.cloud.catalog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medicine.cloud.catalog.entity.DrugImageEntity;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface DrugImageMapper extends BaseMapper<DrugImageEntity> {
    @Select("SELECT id,spu_id,sku_id,content_type,original_name,file_size,image_type,sort,create_time "
            + "FROM drug_image WHERE spu_id=#{spuId} ORDER BY sort,id")
    List<DrugImageEntity> selectMetadataBySpuId(@Param("spuId") Long spuId);

    @Select("SELECT id,spu_id,sku_id,content_type,original_name,file_size,image_type,sort,create_time "
            + "FROM drug_image ORDER BY id DESC LIMIT #{limit} OFFSET #{offset}")
    List<DrugImageEntity> selectMetadataPage(@Param("offset") int offset, @Param("limit") int limit);

    @Select("SELECT COUNT(*) FROM drug_image")
    long countAll();

    @Select("SELECT * FROM drug_image WHERE id=#{id}")
    DrugImageEntity selectContent(@Param("id") Long id);

    @Update("UPDATE drug_image SET image_data=#{imageData},content_type=#{contentType},original_name=#{originalName},"
            + "file_size=#{fileSize} WHERE id=#{id}")
    int updateContent(@Param("id") Long id, @Param("imageData") byte[] imageData,
                      @Param("contentType") String contentType,
                      @Param("originalName") String originalName,
                      @Param("fileSize") long fileSize);
}
