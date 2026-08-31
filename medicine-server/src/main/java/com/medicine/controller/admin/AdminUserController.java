package com.medicine.controller.admin;

import com.medicine.controller.common.BaseCrudController;
import com.medicine.pojo.dto.AdminUserDTO;
import com.medicine.pojo.entity.AdminUser;
import com.medicine.pojo.vo.AdminUserVO;
import com.medicine.service.AdminUserService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/admin-users")
public class AdminUserController extends BaseCrudController<AdminUser, AdminUserDTO, AdminUserVO> {

    public AdminUserController(AdminUserService service) {
        super(service, AdminUser.class, AdminUserVO.class);
    }
}
