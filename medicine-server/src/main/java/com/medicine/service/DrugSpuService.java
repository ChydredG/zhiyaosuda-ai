package com.medicine.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.medicine.pojo.entity.DrugSpu;

import java.util.List;

public interface DrugSpuService extends IService<DrugSpu> {

    DrugSpu createWithCategories(DrugSpu drugSpu, List<Long> categoryIds);

    DrugSpu updateWithCategories(Long id, DrugSpu drugSpu, List<Long> categoryIds);

    void replaceCategories(Long id, List<Long> categoryIds);

    List<DrugSpu> listByCategoryId(Long categoryId);
}
