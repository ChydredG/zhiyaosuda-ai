package com.medicine.controller.admin;

import com.medicine.controller.common.BaseCrudController;
import com.medicine.pojo.entity.DrugBrand;
import com.medicine.service.DrugBrandService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/drug-brands")
public class DrugBrandController extends BaseCrudController<DrugBrand> {

    public DrugBrandController(DrugBrandService service) {
        super(service);
    }
}
