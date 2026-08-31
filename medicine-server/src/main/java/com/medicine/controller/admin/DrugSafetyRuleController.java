package com.medicine.controller.admin;

import com.medicine.controller.common.BaseCrudController;
import com.medicine.pojo.dto.DrugSafetyRuleDTO;
import com.medicine.pojo.entity.DrugSafetyRule;
import com.medicine.pojo.vo.DrugSafetyRuleVO;
import com.medicine.service.DrugSafetyRuleService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/drug-safety-rules")
public class DrugSafetyRuleController extends BaseCrudController<DrugSafetyRule, DrugSafetyRuleDTO, DrugSafetyRuleVO> {

    public DrugSafetyRuleController(DrugSafetyRuleService service) {
        super(service, DrugSafetyRule.class, DrugSafetyRuleVO.class);
    }
}
