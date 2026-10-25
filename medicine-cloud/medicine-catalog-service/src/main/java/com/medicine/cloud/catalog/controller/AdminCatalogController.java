package com.medicine.cloud.catalog.controller;

import com.medicine.cloud.catalog.service.AdminCatalogService;
import com.medicine.cloud.catalog.vo.CategoryView;
import com.medicine.cloud.catalog.vo.DrugCategoryRelationView;
import com.medicine.cloud.catalog.vo.DrugImageView;
import com.medicine.cloud.catalog.vo.DrugSkuView;
import com.medicine.cloud.catalog.vo.DrugSpuView;
import com.medicine.cloud.common.api.Result;
import com.medicine.cloud.common.api.PageResult;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
public class AdminCatalogController {
    private final AdminCatalogService service;
    public AdminCatalogController(AdminCatalogService service) { this.service = service; }

    @GetMapping("/api/admin/drug-categories/page") public Result<PageResult<CategoryView>> categories(@RequestParam(defaultValue="1") int current,@RequestParam(defaultValue="20") int size) { return Result.success(service.categoryPage(current,size)); }
    @GetMapping("/api/admin/drug-categories/{id}") public Result<CategoryView> category(@PathVariable Long id) { return Result.success(service.category(id)); }
    @PostMapping("/api/admin/drug-categories") public Result<CategoryView> createCategory(@RequestBody Map<String,Object> body) { return Result.success(service.createCategory(body)); }
    @PutMapping("/api/admin/drug-categories/{id}") public Result<CategoryView> updateCategory(@PathVariable Long id,@RequestBody Map<String,Object> body) { return Result.success(service.updateCategory(id,body)); }
    @DeleteMapping("/api/admin/drug-categories/{id}") public Result<Void> deleteCategory(@PathVariable Long id) { service.deleteCategory(id); return Result.success(); }

    @GetMapping("/api/admin/drug-spus/page") public Result<PageResult<DrugSpuView>> spus(@RequestParam(defaultValue="1") int current,@RequestParam(defaultValue="20") int size) { return Result.success(service.spuPage(current,size)); }
    @GetMapping("/api/admin/drug-spus/by-category/{categoryId}") public Result<List<DrugSpuView>> spusByCategory(@PathVariable Long categoryId) { return Result.success(service.spusByCategory(categoryId)); }
    @PutMapping("/api/admin/drug-spus/{id}/categories") public Result<Void> replaceCategories(@PathVariable Long id,@RequestBody Map<String,Object> body) { service.replaceSpuCategories(id,body); return Result.success(); }
    @GetMapping("/api/admin/drug-spus/{id}") public Result<DrugSpuView> spu(@PathVariable Long id) { return Result.success(service.spu(id)); }
    @PostMapping("/api/admin/drug-spus") public Result<DrugSpuView> createSpu(@RequestBody Map<String,Object> body) { return Result.success(service.createSpu(body)); }
    @PutMapping("/api/admin/drug-spus/{id}") public Result<DrugSpuView> updateSpu(@PathVariable Long id,@RequestBody Map<String,Object> body) { return Result.success(service.updateSpu(id,body)); }
    @DeleteMapping("/api/admin/drug-spus/{id}") public Result<Void> deleteSpu(@PathVariable Long id) { service.deleteSpu(id); return Result.success(); }

    @GetMapping("/api/admin/drug-skus/page") public Result<PageResult<DrugSkuView>> skus(@RequestParam(defaultValue="1") int current,@RequestParam(defaultValue="20") int size) { return Result.success(service.skuPage(current,size)); }
    @GetMapping("/api/admin/drug-skus/{id}") public Result<DrugSkuView> sku(@PathVariable Long id) { return Result.success(service.sku(id)); }
    @PostMapping("/api/admin/drug-skus") public Result<DrugSkuView> createSku(@RequestBody Map<String,Object> body) { return Result.success(service.createSku(body)); }
    @PutMapping("/api/admin/drug-skus/{id}") public Result<DrugSkuView> updateSku(@PathVariable Long id,@RequestBody Map<String,Object> body) { return Result.success(service.updateSku(id,body)); }
    @DeleteMapping("/api/admin/drug-skus/{id}") public Result<Void> deleteSku(@PathVariable Long id) { service.deleteSku(id); return Result.success(); }

    @GetMapping("/api/admin/drug-category-relations/page") public Result<PageResult<DrugCategoryRelationView>> relations(@RequestParam(defaultValue="1") int current,@RequestParam(defaultValue="20") int size) { return Result.success(service.relationPage(current,size)); }
    @PostMapping("/api/admin/drug-category-relations") public Result<DrugCategoryRelationView> createRelation(@RequestBody Map<String,Object> body) { return Result.success(service.createRelation(body)); }
    @PutMapping("/api/admin/drug-category-relations/{id}") public Result<DrugCategoryRelationView> updateRelation(@PathVariable Long id,@RequestBody Map<String,Object> body) { return Result.success(service.updateRelation(id,body)); }
    @DeleteMapping("/api/admin/drug-category-relations/{id}") public Result<Void> deleteRelation(@PathVariable Long id) { service.deleteRelation(id); return Result.success(); }

    @GetMapping("/api/admin/drug-images/page") public Result<PageResult<DrugImageView>> images(@RequestParam(defaultValue="1") int current,@RequestParam(defaultValue="20") int size) { return Result.success(service.imagePage(current,size)); }
    @GetMapping("/api/admin/drug-images/{id}") public Result<DrugImageView> image(@PathVariable Long id) { return Result.success(service.image(id)); }
    @PutMapping("/api/admin/drug-images/{id}") public Result<DrugImageView> updateImage(@PathVariable Long id,@RequestBody Map<String,Object> body) { return Result.success(service.updateImage(id,body)); }
    @DeleteMapping("/api/admin/drug-images/{id}") public Result<Void> deleteImage(@PathVariable Long id) { service.deleteImage(id); return Result.success(); }
}
