package com.medicine.controller.admin;

import com.medicine.controller.common.BaseCrudController;
import com.medicine.pojo.dto.UserAccountDTO;
import com.medicine.pojo.entity.UserAccount;
import com.medicine.pojo.vo.UserAccountVO;
import com.medicine.service.UserAccountService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/users")
public class UserAccountController extends BaseCrudController<UserAccount, UserAccountDTO, UserAccountVO> {

    public UserAccountController(UserAccountService service) {
        super(service, UserAccount.class, UserAccountVO.class);
    }
}
