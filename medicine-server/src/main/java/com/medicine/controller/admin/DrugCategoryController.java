package com.medicine.controller.admin;

import com.medicine.common.result.Result;
import com.medicine.controller.common.BaseCrudController;
import com.medicine.pojo.dto.DrugCategoryDTO;
import com.medicine.pojo.entity.DrugCategory;
import com.medicine.pojo.vo.DrugCategoryVO;
import com.medicine.service.DrugCategoryService;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/admin/drug-categories")
public class DrugCategoryController extends BaseCrudController<DrugCategory, DrugCategoryDTO, DrugCategoryVO> {

    private final DrugCategoryService service;

    public DrugCategoryController(DrugCategoryService service) {
        super(service, DrugCategory.class, DrugCategoryVO.class);
        this.service = service;
    }

    /**
     * 创建新的药品分类
     * @param dto
     * @return
     */
    @Override
    @PostMapping
    public Result<DrugCategoryVO> create(@Valid @RequestBody DrugCategoryDTO dto) {
        DrugCategory category = new DrugCategory();
        BeanUtils.copyProperties(dto, category);
        return Result.success(toVo(service.createWithHierarchyRules(category)));
    }

    /**
     * 更新药品分类
     * @param id
     * @param dto
     * @return
     */
    @Override
    @PutMapping("/{id}")
    public Result<DrugCategoryVO> update(@PathVariable Long id, @Valid @RequestBody DrugCategoryDTO dto) {
        DrugCategory category = new DrugCategory();
        BeanUtils.copyProperties(dto, category);
        return Result.success(toVo(service.updateWithHierarchyRules(id, category)));
    }

    /**
     * 实体类转vo
     * @param category
     * @return
     */
    private DrugCategoryVO toVo(DrugCategory category) {
        DrugCategoryVO vo = new DrugCategoryVO();
        BeanUtils.copyProperties(category, vo);
        return vo;
    }
}
