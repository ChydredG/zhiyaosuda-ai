package com.medicine.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserDrugDetailVO {
    private DrugSpuVO spu;
    private List<DrugCategoryVO> categories;
    private List<UserDrugSkuVO> skus;
    private List<DrugImageVO> images;
}
