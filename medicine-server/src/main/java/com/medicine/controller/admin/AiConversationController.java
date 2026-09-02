package com.medicine.controller.admin;

import com.medicine.controller.common.BaseReadOnlyController;
import com.medicine.pojo.entity.AiConversation;
import com.medicine.pojo.vo.AiConversationVO;
import com.medicine.service.AiConversationService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/ai-conversations")
public class AiConversationController extends BaseReadOnlyController<AiConversation, AiConversationVO> {

    public AiConversationController(AiConversationService service) {
        super(service, AiConversationVO.class);
    }
}
