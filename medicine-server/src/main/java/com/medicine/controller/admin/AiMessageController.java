package com.medicine.controller.admin;

import com.medicine.controller.common.BaseCrudController;
import com.medicine.pojo.entity.AiMessage;
import com.medicine.service.AiMessageService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/ai-messages")
public class AiMessageController extends BaseCrudController<AiMessage> {

    public AiMessageController(AiMessageService service) {
        super(service);
    }
}
