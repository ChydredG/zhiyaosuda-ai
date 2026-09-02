package com.medicine.service;

import com.medicine.pojo.vo.PageVO;
import com.medicine.pojo.vo.UserDrugDetailVO;
import com.medicine.pojo.vo.UserDrugListItemVO;

public interface UserDrugCatalogService {

    PageVO<UserDrugListItemVO> page(Long categoryId, String keyword, String sort, long current, long size);

    UserDrugDetailVO detail(Long spuId);
}
