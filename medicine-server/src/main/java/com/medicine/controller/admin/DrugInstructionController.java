package com.medicine.controller.admin;

import com.medicine.controller.common.BaseCrudController;
import com.medicine.pojo.dto.DrugInstructionDTO;
import com.medicine.pojo.entity.DrugInstruction;
import com.medicine.pojo.vo.DrugInstructionVO;
import com.medicine.service.DrugInstructionService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/drug-instructions")
public class DrugInstructionController extends BaseCrudController<DrugInstruction, DrugInstructionDTO, DrugInstructionVO> {

    public DrugInstructionController(DrugInstructionService service) {
        super(service, DrugInstruction.class, DrugInstructionVO.class);
    }
}
