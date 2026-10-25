package com.medicine.cloud.catalog.controller;

import com.medicine.cloud.catalog.service.CatalogService;
import com.medicine.cloud.catalog.vo.CategoryView;
import com.medicine.cloud.catalog.vo.DrugDetailView;
import com.medicine.cloud.catalog.vo.DrugSpuView;
import com.medicine.cloud.common.api.PageResult;
import com.medicine.cloud.common.api.Result;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class UserCatalogController {
    private final CatalogService catalogService;

    public UserCatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/api/user/catalog/categories")
    public Result<List<CategoryView>> categories() {
        return Result.success(catalogService.categories());
    }

    @GetMapping("/api/user/drugs")
    public Result<PageResult<DrugSpuView>> search(@RequestParam(required = false) String keyword,
                                                  @RequestParam(required = false) Long categoryId,
                                                  @RequestParam(defaultValue = "default") String sort,
                                                  @RequestParam(defaultValue = "1") int current,
                                                  @RequestParam(defaultValue = "20") int size) {
        return Result.success(catalogService.searchPage(keyword, categoryId, sort, current, size));
    }

    @GetMapping("/api/user/drugs/{spuId}")
    public Result<DrugDetailView> detail(@PathVariable Long spuId) {
        return Result.success(catalogService.detail(spuId));
    }
}
