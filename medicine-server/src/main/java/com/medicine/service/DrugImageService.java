package com.medicine.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.medicine.pojo.dto.DrugImageDTO;
import com.medicine.pojo.entity.DrugImage;
import org.springframework.web.multipart.MultipartFile;

public interface DrugImageService extends IService<DrugImage> {

    DrugImage createImage(Long spuId, Long skuId, String imageType, Integer sort, MultipartFile file);

    DrugImage replaceImage(Long id, MultipartFile file);

    DrugImage updateMetadata(Long id, DrugImageDTO dto);

    DrugImage getWithData(Long id);
}
