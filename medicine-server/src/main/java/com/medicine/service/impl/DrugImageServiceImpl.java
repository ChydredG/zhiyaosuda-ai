package com.medicine.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.medicine.common.exception.BusinessException;
import com.medicine.mapper.DrugImageMapper;
import com.medicine.pojo.dto.DrugImageDTO;
import com.medicine.pojo.entity.DrugImage;
import com.medicine.pojo.entity.DrugSku;
import com.medicine.service.DrugImageService;
import com.medicine.service.DrugSkuService;
import com.medicine.service.DrugSpuService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

@Service
public class DrugImageServiceImpl extends ServiceImpl<DrugImageMapper, DrugImage> implements DrugImageService {

    private static final long MAX_IMAGE_SIZE = 5L * 1024 * 1024;
    private static final Set<String> ALLOWED_EXTENSIONS = new HashSet<String>(
            Arrays.asList("jpg", "jpeg", "png", "webp"));
    private static final Set<String> ALLOWED_CONTENT_TYPES = new HashSet<String>(
            Arrays.asList("image/jpeg", "image/png", "image/webp"));
    private static final Set<String> ALLOWED_IMAGE_TYPES = new HashSet<String>(
            Arrays.asList("MAIN", "DETAIL", "PACKAGE", "INSTRUCTION"));

    private final DrugSpuService drugSpuService;
    private final DrugSkuService drugSkuService;

    public DrugImageServiceImpl(DrugSpuService drugSpuService, DrugSkuService drugSkuService) {
        this.drugSpuService = drugSpuService;
        this.drugSkuService = drugSkuService;
    }

    @Override
    public DrugImage createImage(Long spuId, Long skuId, String imageType, Integer sort, MultipartFile file) {
        validateOwnership(spuId, skuId);
        validateImageType(imageType);
        DrugImage image = new DrugImage();
        image.setSpuId(spuId);
        image.setSkuId(skuId);
        image.setImageType(imageType);
        image.setSort(sort == null ? 0 : sort);
        fillContent(image, file);
        if (!save(image)) {
            throw new BusinessException("IMAGE_SAVE_FAILED", "图片保存失败，请稍后重试");
        }
        return getById(image.getId());
    }

    @Override
    public DrugImage replaceImage(Long id, MultipartFile file) {
        DrugImage current = getById(id);
        if (current == null) {
            throw new BusinessException("IMAGE_NOT_FOUND", "图片不存在");
        }
        DrugImage update = new DrugImage();
        update.setId(id);
        fillContent(update, file);
        if (!updateById(update)) {
            throw new BusinessException("IMAGE_SAVE_FAILED", "图片替换失败，请稍后重试");
        }
        return getById(id);
    }

    @Override
    public DrugImage updateMetadata(Long id, DrugImageDTO dto) {
        if (getById(id) == null) {
            throw new BusinessException("IMAGE_NOT_FOUND", "图片不存在");
        }
        validateOwnership(dto.getSpuId(), dto.getSkuId());
        validateImageType(dto.getImageType());
        boolean updated = lambdaUpdate()
                .eq(DrugImage::getId, id)
                .set(DrugImage::getSpuId, dto.getSpuId())
                .set(DrugImage::getSkuId, dto.getSkuId())
                .set(DrugImage::getImageType, dto.getImageType())
                .set(DrugImage::getSort, dto.getSort() == null ? 0 : dto.getSort())
                .update();
        if (!updated) {
            throw new BusinessException("IMAGE_SAVE_FAILED", "图片信息修改失败");
        }
        return getById(id);
    }

    @Override
    public DrugImage getWithData(Long id) {
        return baseMapper.selectWithDataById(id);
    }

    private void fillContent(DrugImage image, MultipartFile file) {
        validateFile(file);
        try {
            image.setImageData(file.getBytes());
        } catch (IOException exception) {
            throw new BusinessException("IMAGE_READ_FAILED", "图片读取失败，请重新选择文件");
        }
        image.setContentType(file.getContentType());
        image.setOriginalName(StringUtils.cleanPath(file.getOriginalFilename()));
        image.setFileSize(file.getSize());
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("EMPTY_IMAGE", "请选择需要上传的图片");
        }
        if (file.getSize() > MAX_IMAGE_SIZE) {
            throw new BusinessException("IMAGE_TOO_LARGE", "图片大小不能超过 5 MB");
        }
        String originalName = StringUtils.cleanPath(file.getOriginalFilename());
        String extension = StringUtils.getFilenameExtension(originalName);
        if (!StringUtils.hasText(extension)
                || !ALLOWED_EXTENSIONS.contains(extension.toLowerCase(Locale.ROOT))
                || !ALLOWED_CONTENT_TYPES.contains(file.getContentType())) {
            throw new BusinessException("UNSUPPORTED_IMAGE", "仅支持 JPG、PNG、WebP 图片");
        }
    }

    private void validateImageType(String imageType) {
        if (!ALLOWED_IMAGE_TYPES.contains(imageType)) {
            throw new BusinessException("INVALID_IMAGE_TYPE", "图片类型不合法");
        }
    }

    private void validateOwnership(Long spuId, Long skuId) {
        if (spuId == null || drugSpuService.getById(spuId) == null) {
            throw new BusinessException("SPU_NOT_FOUND", "图片所属药品不存在");
        }
        if (skuId == null) {
            return;
        }
        DrugSku sku = drugSkuService.getById(skuId);
        if (sku == null || !spuId.equals(sku.getSpuId())) {
            throw new BusinessException("SKU_NOT_MATCH", "图片所属规格不存在或不属于当前药品");
        }
    }
}
