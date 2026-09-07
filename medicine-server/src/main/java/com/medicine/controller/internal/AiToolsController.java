package com.medicine.controller.internal;

import com.medicine.pojo.agent.tools.AiDrugDetailVO;
import com.medicine.pojo.agent.tools.AiDrugSearchRequest;
import com.medicine.pojo.agent.tools.AiDrugSearchResponseVO;
import com.medicine.pojo.agent.tools.AiDrugSkuVO;
import com.medicine.service.AiDrugToolService;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

/**
 * 该controller专门接收agent发来的请求，来查询药品相关信息
 */
@RestController
@RequestMapping("/api/internal/ai/tools")
public class AiToolsController {

    private final AiDrugToolService aiDrugToolService;

    public AiToolsController(AiDrugToolService aiDrugToolService) {
        this.aiDrugToolService = aiDrugToolService;
    }

    @PostMapping("/drugs/search")
    public AiDrugSearchResponseVO searchDrugs(@Valid @RequestBody AiDrugSearchRequest request){
        return aiDrugToolService.search(request);
    }


    @GetMapping("/drugs/{spuId}")
    public AiDrugDetailVO getDrugDetail(@PathVariable Long spuId){
        return aiDrugToolService.detail(spuId);
    }

    @GetMapping("/drugs/{spuId}/skus")
    public List<AiDrugSkuVO> listDrugSkus(@PathVariable Long spuId){
        return aiDrugToolService.listAvailableSkus(spuId);
    }


}
