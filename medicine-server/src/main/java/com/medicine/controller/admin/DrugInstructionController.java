package com.medicine.controller.admin;

import com.medicine.controller.common.BaseCrudController;
import com.medicine.pojo.entity.DrugInstruction;
import com.medicine.service.DrugInstructionService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/drug-instructions")
public class DrugInstructionController extends BaseCrudController<DrugInstruction> {

    public DrugInstructionController(DrugInstructionService service) {
        super(service);
    }
}
