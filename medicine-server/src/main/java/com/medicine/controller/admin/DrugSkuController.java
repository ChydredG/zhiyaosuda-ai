package com.medicine.controller.admin;

import com.medicine.controller.common.BaseCrudController;
import com.medicine.pojo.dto.DrugSkuDTO;
import com.medicine.pojo.entity.DrugSku;
import com.medicine.pojo.vo.DrugSkuVO;
import com.medicine.service.DrugSkuService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/drug-skus")
public class DrugSkuController extends BaseCrudController<DrugSku, DrugSkuDTO, DrugSkuVO> {

    public DrugSkuController(DrugSkuService service) {
        super(service, DrugSku.class, DrugSkuVO.class);
    }
}
