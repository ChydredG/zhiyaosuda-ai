package com.medicine.cloud.catalog.vo;

import lombok.Data;

import java.util.List;

@Data
public class DrugDetailView {
    private DrugSpuView spu;
    private List<DrugSkuView> skus;
    private List<DrugImageView> images;
    private List<CategoryView> categories;
}
