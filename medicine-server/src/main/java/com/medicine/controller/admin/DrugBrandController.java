package com.medicine.controller.admin;

import com.medicine.controller.common.BaseCrudController;
import com.medicine.pojo.dto.DrugBrandDTO;
import com.medicine.pojo.entity.DrugBrand;
import com.medicine.pojo.vo.DrugBrandVO;
import com.medicine.service.DrugBrandService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/drug-brands")
public class DrugBrandController extends BaseCrudController<DrugBrand, DrugBrandDTO, DrugBrandVO> {

    public DrugBrandController(DrugBrandService service) {
        super(service, DrugBrand.class, DrugBrandVO.class);
    }
}
