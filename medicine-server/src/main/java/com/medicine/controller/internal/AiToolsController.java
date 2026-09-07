package com.medicine.controller.internal;

import com.medicine.pojo.entity.DrugSku;
import org.springframework.web.bind.annotation.*;

/**
 * 该controller专门接收agent发来的请求，来查询药品相关信息
 */
@RestController
@RequestMapping("/api/internal/ai/tools")
public class AiToolsController {

    @PostMapping("/drugs/search")
    public DrugSku searchDrugs(){
        return null;
    }


    @GetMapping("/drugs/{spuId}")
    public DrugSku searchDrugsBySpuId(@PathVariable String spuId){
        return null;
    }

    @GetMapping("/drugs/{spuId}/skus")
    public DrugSku searchDrugsSkuBySpuId(@PathVariable String spuId){
        return null;
    }


}
