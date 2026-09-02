package com.medicine.controller.user;

import com.medicine.common.result.Result;
import com.medicine.pojo.entity.DrugCategory;
import com.medicine.pojo.entity.DrugImage;
import com.medicine.pojo.vo.DrugCategoryVO;
import com.medicine.service.DrugCategoryService;
import com.medicine.service.DrugImageService;
import org.springframework.beans.BeanUtils;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/user/catalog")
public class UserCatalogController {

    private final DrugCategoryService categoryService;
    private final DrugImageService imageService;

    public UserCatalogController(DrugCategoryService categoryService,
                                 DrugImageService imageService) {
        this.categoryService = categoryService;
        this.imageService = imageService;
    }

    @GetMapping("/categories")
    public Result<List<DrugCategoryVO>> categories() {
        return Result.success(categoryService.lambdaQuery()
                .eq(DrugCategory::getStatus, 1)
                .orderByAsc(DrugCategory::getSort)
                .orderByAsc(DrugCategory::getId)
                .list().stream()
                .map(this::toCategoryVo)
                .collect(Collectors.toList()));
    }

    @GetMapping("/images/{id}/content")
    public ResponseEntity<byte[]> imageContent(@PathVariable Long id) {
        DrugImage image = imageService.getWithData(id);
        if (image == null || image.getImageData() == null) {
            return ResponseEntity.notFound().build();
        }
        MediaType mediaType;
        try {
            mediaType = MediaType.parseMediaType(image.getContentType());
        } catch (Exception exception) {
            mediaType = MediaType.APPLICATION_OCTET_STREAM;
        }
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(mediaType);
        headers.setContentLength(image.getImageData().length);
        headers.setCacheControl(CacheControl.maxAge(1, TimeUnit.HOURS).cachePublic());
        headers.setContentDisposition(ContentDisposition.inline()
                .filename(image.getOriginalName(), StandardCharsets.UTF_8)
                .build());
        return ResponseEntity.ok().headers(headers).body(image.getImageData());
    }

    private DrugCategoryVO toCategoryVo(DrugCategory entity) {
        DrugCategoryVO vo = new DrugCategoryVO();
        BeanUtils.copyProperties(entity, vo);
        return vo;
    }

}
