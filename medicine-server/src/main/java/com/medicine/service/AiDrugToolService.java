package com.medicine.service;


import com.medicine.pojo.agent.tools.AiDrugSearchRequest;
import com.medicine.pojo.agent.tools.AiDrugSearchResponseVO;
import com.medicine.pojo.agent.tools.AiDrugDetailVO;
import com.medicine.pojo.agent.tools.AiDrugSkuVO;

import java.util.List;

public interface AiDrugToolService {

    AiDrugSearchResponseVO search(AiDrugSearchRequest request);

    AiDrugDetailVO detail(Long spuId);

    List<AiDrugSkuVO> listAvailableSkus(Long spuId);
}
