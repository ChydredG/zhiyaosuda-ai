package com.medicine.controller.admin;

import com.medicine.controller.common.BaseCrudController;
import com.medicine.pojo.entity.DrugCategory;
import com.medicine.service.DrugCategoryService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/drug-categories")
public class DrugCategoryController extends BaseCrudController<DrugCategory> {

    public DrugCategoryController(DrugCategoryService service) {
        super(service);
    }
}
