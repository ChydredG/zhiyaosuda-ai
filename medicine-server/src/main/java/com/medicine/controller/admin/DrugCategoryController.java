package com.medicine.controller.admin;

import com.medicine.controller.common.BaseCrudController;
import com.medicine.pojo.dto.DrugCategoryDTO;
import com.medicine.pojo.entity.DrugCategory;
import com.medicine.pojo.vo.DrugCategoryVO;
import com.medicine.service.DrugCategoryService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/drug-categories")
public class DrugCategoryController extends BaseCrudController<DrugCategory, DrugCategoryDTO, DrugCategoryVO> {

    public DrugCategoryController(DrugCategoryService service) {
        super(service, DrugCategory.class, DrugCategoryVO.class);
    }
}
