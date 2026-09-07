package com.medicine.service;


import com.medicine.pojo.agent.tools.AiDrugSearchRequest;
import com.medicine.pojo.agent.tools.AiDrugSearchResponseVO;

public interface AiDrugToolService {

    AiDrugSearchResponseVO search(AiDrugSearchRequest request);
}
