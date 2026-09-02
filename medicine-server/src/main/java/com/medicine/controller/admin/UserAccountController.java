package com.medicine.controller.admin;

import com.medicine.controller.common.BaseReadOnlyController;
import com.medicine.pojo.entity.UserAccount;
import com.medicine.pojo.vo.UserAccountVO;
import com.medicine.service.UserAccountService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/users")
public class UserAccountController extends BaseReadOnlyController<UserAccount, UserAccountVO> {

    public UserAccountController(UserAccountService service) {
        super(service, UserAccountVO.class);
    }
}
