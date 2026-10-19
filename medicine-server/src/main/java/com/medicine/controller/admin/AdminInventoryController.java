package com.medicine.controller.admin;

import com.medicine.common.result.Result;
import com.medicine.interceptor.AdminAuthInterceptor;
import com.medicine.pojo.dto.InventoryAdjustDTO;
import com.medicine.pojo.vo.InventoryChangeVO;
import com.medicine.pojo.vo.InventorySkuVO;
import com.medicine.pojo.vo.PageVO;
import com.medicine.service.AdminInventoryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/** 管理端库存预警、流水和人工调整接口。 */
@RestController
@RequestMapping("/api/admin/inventory")
public class AdminInventoryController {
    private final AdminInventoryService inventoryService;

    public AdminInventoryController(AdminInventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping("/low-stock")
    public Result<PageVO<InventorySkuVO>> lowStock(@RequestParam(defaultValue = "1") long current,
                                                   @RequestParam(defaultValue = "20") long size) {
        return Result.success(inventoryService.lowStock(current, size));
    }

    @GetMapping("/changes/page")
    public Result<PageVO<InventoryChangeVO>> changes(@RequestParam(defaultValue = "1") long current,
                                                     @RequestParam(defaultValue = "20") long size,
                                                     @RequestParam(required = false) Long skuId,
                                                     @RequestParam(required = false) String changeType) {
        return Result.success(inventoryService.changes(current, size, skuId, changeType));
    }

    @PostMapping("/adjust")
    public Result<InventorySkuVO> adjust(@RequestAttribute(AdminAuthInterceptor.ADMIN_ID_ATTRIBUTE) Long adminId,
                                         @Valid @RequestBody InventoryAdjustDTO dto) {
        return Result.success(inventoryService.adjust(adminId, dto));
    }
}
