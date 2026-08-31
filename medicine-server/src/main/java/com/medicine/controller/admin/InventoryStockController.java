package com.medicine.controller.admin;

import com.medicine.controller.common.BaseCrudController;
import com.medicine.pojo.entity.InventoryStock;
import com.medicine.service.InventoryStockService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/inventory-stocks")
public class InventoryStockController extends BaseCrudController<InventoryStock> {

    public InventoryStockController(InventoryStockService service) {
        super(service);
    }
}
