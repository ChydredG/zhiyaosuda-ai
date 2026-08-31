package com.medicine.controller.admin;

import com.medicine.controller.common.BaseCrudController;
import com.medicine.pojo.entity.UserHealthProfile;
import com.medicine.service.UserHealthProfileService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/health-profiles")
public class UserHealthProfileController extends BaseCrudController<UserHealthProfile> {

    public UserHealthProfileController(UserHealthProfileService service) {
        super(service);
    }
}
