package com.medicine.controller.admin;

import com.medicine.controller.common.BaseReadOnlyController;
import com.medicine.pojo.entity.UserAddress;
import com.medicine.pojo.vo.UserAddressVO;
import com.medicine.service.UserAddressService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/user-addresses")
public class UserAddressController extends BaseReadOnlyController<UserAddress, UserAddressVO> {

    public UserAddressController(UserAddressService service) {
        super(service, UserAddressVO.class);
    }
}
