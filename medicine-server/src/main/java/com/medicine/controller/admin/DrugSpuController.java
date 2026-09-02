package com.medicine.controller.admin;

import com.medicine.common.result.Result;
import com.medicine.controller.common.BaseCrudController;
import com.medicine.pojo.dto.DrugSpuDTO;
import com.medicine.pojo.dto.DrugSpuCategoriesDTO;
import com.medicine.pojo.entity.DrugSpu;
import com.medicine.pojo.vo.DrugSpuVO;
import com.medicine.service.DrugSpuService;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;
import javax.validation.Valid;

@RestController
@RequestMapping("/api/admin/drug-spus")
public class DrugSpuController extends BaseCrudController<DrugSpu, DrugSpuDTO, DrugSpuVO> {

    private final DrugSpuService service;

    public DrugSpuController(DrugSpuService service) {
        super(service, DrugSpu.class, DrugSpuVO.class);
        this.service = service;
    }

    @Override
    @PostMapping
    public Result<DrugSpuVO> create(@Valid @RequestBody DrugSpuDTO dto) {
        DrugSpu entity = new DrugSpu();
        BeanUtils.copyProperties(dto, entity);
        return Result.success(toVo(service.createWithCategories(entity, dto.getCategoryIds())));
    }

    @Override
    @PutMapping("/{id}")
    public Result<DrugSpuVO> update(@PathVariable Long id, @Valid @RequestBody DrugSpuDTO dto) {
        DrugSpu entity = new DrugSpu();
        BeanUtils.copyProperties(dto, entity);
        return Result.success(toVo(service.updateWithCategories(id, entity, dto.getCategoryIds())));
    }

    @GetMapping("/by-category/{categoryId}")
    public Result<List<DrugSpuVO>> listByCategory(@PathVariable Long categoryId) {
        List<DrugSpuVO> records = service.listByCategoryId(categoryId).stream()
                .map(this::toVo)
                .collect(Collectors.toList());
        return Result.success(records);
    }

    @PutMapping("/{id}/categories")
    public Result<Void> replaceCategories(@PathVariable Long id,
                                          @Valid @RequestBody DrugSpuCategoriesDTO dto) {
        service.replaceCategories(id, dto.getCategoryIds());
        return Result.success();
    }

    private DrugSpuVO toVo(DrugSpu entity) {
        DrugSpuVO vo = new DrugSpuVO();
        BeanUtils.copyProperties(entity, vo);
        return vo;
    }
}
