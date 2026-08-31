package com.medicine.controller.admin;

import com.medicine.controller.common.BaseCrudController;
import com.medicine.pojo.dto.DrugSpuDTO;
import com.medicine.pojo.entity.DrugSpu;
import com.medicine.pojo.vo.DrugSpuVO;
import com.medicine.service.DrugSpuService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/drug-spus")
public class DrugSpuController extends BaseCrudController<DrugSpu, DrugSpuDTO, DrugSpuVO> {

    public DrugSpuController(DrugSpuService service) {
        super(service, DrugSpu.class, DrugSpuVO.class);
    }
}
