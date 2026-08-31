package com.medicine.controller.admin;

import com.medicine.controller.common.BaseCrudController;
import com.medicine.pojo.dto.InventoryStockDTO;
import com.medicine.pojo.entity.InventoryStock;
import com.medicine.pojo.vo.InventoryStockVO;
import com.medicine.service.InventoryStockService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/inventory-stocks")
public class InventoryStockController extends BaseCrudController<InventoryStock, InventoryStockDTO, InventoryStockVO> {

    public InventoryStockController(InventoryStockService service) {
        super(service, InventoryStock.class, InventoryStockVO.class);
    }
}
