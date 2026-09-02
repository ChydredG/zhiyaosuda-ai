package com.medicine.controller.user;

import com.medicine.common.result.Result;
import com.medicine.pojo.vo.PageVO;
import com.medicine.pojo.vo.UserDrugDetailVO;
import com.medicine.pojo.vo.UserDrugListItemVO;
import com.medicine.service.UserDrugCatalogService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user/drugs")
public class UserDrugController {

    private final UserDrugCatalogService catalogService;

    public UserDrugController(UserDrugCatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping
    public Result<PageVO<UserDrugListItemVO>> page(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "default") String sort,
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "12") long size) {
        return Result.success(catalogService.page(categoryId, keyword, sort, current, size));
    }

    @GetMapping("/{spuId}")
    public Result<UserDrugDetailVO> detail(@PathVariable Long spuId) {
        return Result.success(catalogService.detail(spuId));
    }
}
