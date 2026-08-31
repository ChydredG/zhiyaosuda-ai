package com.medicine.controller.admin;

import com.medicine.controller.common.BaseCrudController;
import com.medicine.pojo.dto.DrugImageDTO;
import com.medicine.pojo.entity.DrugImage;
import com.medicine.pojo.vo.DrugImageVO;
import com.medicine.service.DrugImageService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/drug-images")
public class DrugImageController extends BaseCrudController<DrugImage, DrugImageDTO, DrugImageVO> {

    public DrugImageController(DrugImageService service) {
        super(service, DrugImage.class, DrugImageVO.class);
    }
}
