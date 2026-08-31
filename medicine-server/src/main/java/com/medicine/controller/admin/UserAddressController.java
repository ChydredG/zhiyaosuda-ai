package com.medicine.controller.admin;

import com.medicine.controller.common.BaseCrudController;
import com.medicine.pojo.dto.UserAddressDTO;
import com.medicine.pojo.entity.UserAddress;
import com.medicine.pojo.vo.UserAddressVO;
import com.medicine.service.UserAddressService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/user-addresses")
public class UserAddressController extends BaseCrudController<UserAddress, UserAddressDTO, UserAddressVO> {

    public UserAddressController(UserAddressService service) {
        super(service, UserAddress.class, UserAddressVO.class);
    }
}
