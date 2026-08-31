package com.medicine.controller.admin;

import com.medicine.controller.common.BaseCrudController;
import com.medicine.pojo.entity.DrugSpu;
import com.medicine.service.DrugSpuService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/drug-spus")
public class DrugSpuController extends BaseCrudController<DrugSpu> {

    public DrugSpuController(DrugSpuService service) {
        super(service);
    }
}
