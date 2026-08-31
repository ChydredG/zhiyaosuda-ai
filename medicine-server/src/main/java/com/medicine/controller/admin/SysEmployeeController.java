package com.medicine.controller.admin;

import com.medicine.controller.common.BaseCrudController;
import com.medicine.pojo.entity.SysEmployee;
import com.medicine.service.SysEmployeeService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/employees")
public class SysEmployeeController extends BaseCrudController<SysEmployee> {

    public SysEmployeeController(SysEmployeeService service) {
        super(service);
    }
}
