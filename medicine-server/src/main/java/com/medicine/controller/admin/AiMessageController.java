package com.medicine.controller.admin;

import com.medicine.controller.common.BaseReadOnlyController;
import com.medicine.pojo.entity.AiMessage;
import com.medicine.pojo.vo.AiMessageVO;
import com.medicine.service.AiMessageService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/ai-messages")
public class AiMessageController extends BaseReadOnlyController<AiMessage, AiMessageVO> {

    public AiMessageController(AiMessageService service) {
        super(service, AiMessageVO.class);
    }
}
