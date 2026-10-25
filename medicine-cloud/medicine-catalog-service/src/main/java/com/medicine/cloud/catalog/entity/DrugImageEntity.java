package com.medicine.cloud.catalog.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("drug_image")
public class DrugImageEntity {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private Long spuId;
    private Long skuId;
    private byte[] imageData;
    private String contentType;
    private String originalName;
    private Long fileSize;
    private String imageType;
    private Integer sort;
    private LocalDateTime createTime;
}
