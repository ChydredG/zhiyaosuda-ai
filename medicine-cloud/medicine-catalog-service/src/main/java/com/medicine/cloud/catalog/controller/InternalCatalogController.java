package com.medicine.cloud.catalog.controller;

import com.medicine.cloud.catalog.service.CatalogService;
import com.medicine.cloud.catalog.vo.CatalogStatsView;
import com.medicine.cloud.catalog.vo.DrugDetailView;
import com.medicine.cloud.catalog.vo.DrugSkuView;
import com.medicine.cloud.catalog.vo.DrugSpuView;
import com.medicine.cloud.common.api.Result;
import com.medicine.cloud.contract.catalog.SkuSnapshot;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
public class InternalCatalogController {
    private final CatalogService catalogService;

    public InternalCatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/internal/catalog/skus/{skuId}")
    public SkuSnapshot sku(@PathVariable Long skuId) {
        return catalogService.sku(skuId);
    }

    @PostMapping("/internal/catalog/skus/snapshots")
    public List<SkuSnapshot> skus(@RequestBody List<Long> skuIds) {
        return catalogService.skus(skuIds);
    }

    @PostMapping("/api/internal/ai/tools/drugs/search")
    public Result<List<DrugSpuView>> aiSearch(@RequestBody Map<String, Object> request) {
        String keyword = request.get("keyword") == null ? "" : String.valueOf(request.get("keyword"));
        int limit = request.get("limit") instanceof Number ? ((Number) request.get("limit")).intValue() : 5;
        return Result.success(catalogService.aiSearch(keyword, limit));
    }

    @GetMapping("/api/internal/ai/tools/drugs/{spuId}")
    public Result<DrugDetailView> aiDetail(@PathVariable Long spuId) {
        return Result.success(catalogService.detail(spuId));
    }

    @GetMapping("/api/internal/ai/tools/drugs/{spuId}/skus")
    public Result<List<DrugSkuView>> aiSkus(@PathVariable Long spuId) {
        return Result.success(catalogService.detail(spuId).getSkus());
    }

    @GetMapping("/internal/catalog/stats")
    public CatalogStatsView stats() {
        return catalogService.stats();
    }
}
