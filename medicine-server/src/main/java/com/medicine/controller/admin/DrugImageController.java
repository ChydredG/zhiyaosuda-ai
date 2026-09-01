package com.medicine.controller.admin;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.medicine.common.result.Result;
import com.medicine.pojo.dto.DrugImageDTO;
import com.medicine.pojo.entity.DrugImage;
import com.medicine.pojo.vo.DrugImageVO;
import com.medicine.pojo.vo.PageVO;
import com.medicine.service.DrugImageService;
import org.springframework.beans.BeanUtils;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin/drug-images")
public class DrugImageController {

    private static final long MAX_PAGE_SIZE = 100L;

    private final DrugImageService service;

    public DrugImageController(DrugImageService service) {
        this.service = service;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<DrugImageVO> upload(
            @RequestParam("spuId") Long spuId,
            @RequestParam(value = "skuId", required = false) Long skuId,
            @RequestParam(value = "imageType", defaultValue = "MAIN") String imageType,
            @RequestParam(value = "sort", defaultValue = "0") Integer sort,
            @RequestParam("file") MultipartFile file) {
        return Result.success(toVo(service.createImage(spuId, skuId, imageType, sort, file)));
    }

    @GetMapping("/{id}/content")
    public ResponseEntity<byte[]> content(@PathVariable Long id) {
        DrugImage image = service.getWithData(id);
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
        headers.setCacheControl(CacheControl.noCache());
        headers.setContentDisposition(ContentDisposition.inline()
                .filename(image.getOriginalName(), StandardCharsets.UTF_8)
                .build());
        return ResponseEntity.ok().headers(headers).body(image.getImageData());
    }

    @PutMapping(value = "/{id}/content", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<DrugImageVO> replaceContent(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        return Result.success(toVo(service.replaceImage(id, file)));
    }

    @GetMapping("/{id}")
    public Result<DrugImageVO> getById(@PathVariable Long id) {
        DrugImage image = service.getById(id);
        return image == null ? Result.error("数据不存在") : Result.success(toVo(image));
    }

    @GetMapping("/page")
    public Result<PageVO<DrugImageVO>> page(
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "20") long size) {
        long safeCurrent = Math.max(current, 1L);
        long safeSize = Math.min(Math.max(size, 1L), MAX_PAGE_SIZE);
        IPage<DrugImage> entityPage = service.page(new Page<DrugImage>(safeCurrent, safeSize));
        List<DrugImageVO> records = entityPage.getRecords().stream()
                .map(this::toVo)
                .collect(Collectors.toList());
        return Result.success(PageVO.<DrugImageVO>builder()
                .current(entityPage.getCurrent())
                .size(entityPage.getSize())
                .total(entityPage.getTotal())
                .pages(entityPage.getPages())
                .records(records)
                .build());
    }

    @PutMapping("/{id}")
    public Result<DrugImageVO> update(@PathVariable Long id, @RequestBody DrugImageDTO dto) {
        return Result.success(toVo(service.updateMetadata(id, dto)));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        if (service.getById(id) == null) {
            return Result.error("数据不存在");
        }
        return service.removeById(id) ? Result.success() : Result.error("删除失败");
    }

    private DrugImageVO toVo(DrugImage image) {
        DrugImageVO vo = new DrugImageVO();
        BeanUtils.copyProperties(image, vo);
        vo.setContentUrl("/api/admin/drug-images/" + image.getId() + "/content");
        return vo;
    }
}
