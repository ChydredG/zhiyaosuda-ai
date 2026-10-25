package com.medicine.cloud.catalog.controller;

import com.medicine.cloud.catalog.entity.DrugImageEntity;
import com.medicine.cloud.catalog.service.CatalogImageService;
import com.medicine.cloud.catalog.vo.DrugImageView;
import com.medicine.cloud.common.api.Result;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
public class CatalogImageController {
    private final CatalogImageService imageService;

    public CatalogImageController(CatalogImageService imageService) {
        this.imageService = imageService;
    }

    @GetMapping({"/api/user/catalog/images/{id}/content", "/api/admin/drug-images/{id}/content"})
    public ResponseEntity<byte[]> content(@PathVariable Long id) {
        DrugImageEntity image = imageService.content(id);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(image.getContentType()))
                .body(image.getImageData());
    }

    @PostMapping(value = "/api/admin/drug-images/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<DrugImageView> upload(@RequestParam Long spuId,
                                        @RequestParam(required = false) Long skuId,
                                        @RequestParam(defaultValue = "DETAIL") String imageType,
                                        @RequestPart MultipartFile file) throws IOException {
        return Result.success(imageService.upload(spuId, skuId, imageType, file));
    }

    @PutMapping(value = "/api/admin/drug-images/{id}/content", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<Void> replaceContent(@PathVariable Long id, @RequestPart MultipartFile file) throws IOException {
        imageService.replaceContent(id, file);
        return Result.success();
    }
}
