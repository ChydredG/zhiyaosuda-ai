package com.medicine.controller.common;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.IService;
import com.medicine.common.result.Result;
import com.medicine.common.exception.BusinessException;
import com.medicine.pojo.entity.IdentifiableEntity;
import com.medicine.pojo.vo.PageVO;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.stream.Collectors;
import javax.validation.Valid;

/**
 * 统一提供基础新增、按 ID 查询、分页、修改和删除接口。
 * 复杂业务动作仍应在各领域 Controller/Service 中单独实现。
 */
public abstract class BaseCrudController<E extends IdentifiableEntity, D, V> {

    private static final long MAX_PAGE_SIZE = 100L;

    private final IService<E> service;
    private final Class<E> entityClass;
    private final Class<V> voClass;

    protected BaseCrudController(IService<E> service, Class<E> entityClass, Class<V> voClass) {
        this.service = service;
        this.entityClass = entityClass;
        this.voClass = voClass;
    }

    @PostMapping
    public Result<V> create(@Valid @RequestBody D dto) {
        E entity = toEntity(dto);
        entity.setId(null);
        if (!service.save(entity)) {
            throw new BusinessException("RESOURCE_CREATE_FAILED", "新增失败");
        }
        return Result.success(toVo(service.getById(entity.getId())));
    }

    @GetMapping("/{id}")
    public Result<V> getById(@PathVariable Long id) {
        E entity = service.getById(id);
        if (entity == null) {
            throw new BusinessException("RESOURCE_NOT_FOUND", "数据不存在");
        }
        return Result.success(toVo(entity));
    }

    @GetMapping("/page")
    public Result<PageVO<V>> page(
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "20") long size) {
        long safeCurrent = Math.max(current, 1L);
        long safeSize = Math.min(Math.max(size, 1L), MAX_PAGE_SIZE);
        IPage<E> entityPage = service.page(new Page<E>(safeCurrent, safeSize));
        List<V> records = entityPage.getRecords().stream()
                .map(this::toVo)
                .collect(Collectors.toList());
        return Result.success(PageVO.<V>builder()
                .current(entityPage.getCurrent())
                .size(entityPage.getSize())
                .total(entityPage.getTotal())
                .pages(entityPage.getPages())
                .records(records)
                .build());
    }

    @PutMapping("/{id}")
    public Result<V> update(@PathVariable Long id, @Valid @RequestBody D dto) {
        if (service.getById(id) == null) {
            throw new BusinessException("RESOURCE_NOT_FOUND", "数据不存在");
        }
        E entity = toEntity(dto);
        entity.setId(id);
        if (!service.updateById(entity)) {
            throw new BusinessException("RESOURCE_UPDATE_FAILED", "修改失败，数据可能已被其他请求更新");
        }
        return Result.success(toVo(service.getById(id)));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        if (service.getById(id) == null) {
            throw new BusinessException("RESOURCE_NOT_FOUND", "数据不存在");
        }
        if (!service.removeById(id)) {
            throw new BusinessException("RESOURCE_DELETE_FAILED", "删除失败");
        }
        return Result.success();
    }

    private E toEntity(D dto) {
        E entity = BeanUtils.instantiateClass(entityClass);
        BeanUtils.copyProperties(dto, entity);
        return entity;
    }

    private V toVo(E entity) {
        V vo = BeanUtils.instantiateClass(voClass);
        BeanUtils.copyProperties(entity, vo);
        return vo;
    }
}
