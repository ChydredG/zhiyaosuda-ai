package com.medicine.cloud.catalog.service;

import com.medicine.cloud.catalog.entity.DrugImageEntity;
import com.medicine.cloud.catalog.mapper.DrugImageMapper;
import com.medicine.cloud.catalog.vo.DrugImageView;
import com.medicine.cloud.common.exception.BusinessException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Service
public class CatalogImageService {
    private final DrugImageMapper imageMapper;
    private final CatalogService catalogService;

    public CatalogImageService(DrugImageMapper imageMapper, CatalogService catalogService) {
        this.imageMapper = imageMapper;
        this.catalogService = catalogService;
    }

    public DrugImageEntity content(Long id) {
        DrugImageEntity image = imageMapper.selectContent(id);
        if (image == null) throw new BusinessException("IMAGE_NOT_FOUND", "图片不存在");
        return image;
    }

    public DrugImageView upload(Long spuId, Long skuId, String imageType, MultipartFile file)
            throws IOException {
        validate(file);
        DrugImageEntity image = new DrugImageEntity();
        image.setSpuId(spuId);
        image.setSkuId(skuId);
        image.setImageData(file.getBytes());
        image.setContentType(file.getContentType());
        image.setOriginalName(file.getOriginalFilename());
        image.setFileSize(file.getSize());
        image.setImageType(imageType);
        image.setSort(0);
        imageMapper.insert(image);
        return catalogService.toView(imageMapper.selectContent(image.getId()), true);
    }

    public void replaceContent(Long id, MultipartFile file) throws IOException {
        validate(file);
        if (imageMapper.updateContent(id, file.getBytes(), file.getContentType(),
                file.getOriginalFilename(), file.getSize()) != 1) {
            throw new BusinessException("IMAGE_NOT_FOUND", "图片不存在");
        }
    }

    private void validate(MultipartFile file) {
        if (file.isEmpty() || file.getSize() > 5L * 1024 * 1024) {
            throw new BusinessException("IMAGE_INVALID", "图片为空或超过 5MB");
        }
        String contentType = file.getContentType();
        if (!("image/jpeg".equals(contentType) || "image/png".equals(contentType)
                || "image/webp".equals(contentType))) {
            throw new BusinessException("IMAGE_TYPE_INVALID", "仅支持 JPG、PNG、WebP");
        }
    }
}
