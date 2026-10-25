package com.medicine.cloud.catalog.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DrugImageView {
    private Long id;
    private Long spuId;
    private Long skuId;
    private String contentType;
    private String originalName;
    private Long fileSize;
    private String imageType;
    private Integer sort;
    private LocalDateTime createTime;
    private String contentUrl;
}
