package com.medicine.controller.admin;

import com.medicine.controller.common.BaseReadOnlyController;
import com.medicine.pojo.entity.DrugCategoryRelation;
import com.medicine.pojo.vo.DrugCategoryRelationVO;
import com.medicine.service.DrugCategoryRelationService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/drug-category-relations")
public class DrugCategoryRelationController
        extends BaseReadOnlyController<DrugCategoryRelation, DrugCategoryRelationVO> {

    public DrugCategoryRelationController(DrugCategoryRelationService service) {
        super(service, DrugCategoryRelationVO.class);
    }
}
