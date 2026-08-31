package com.medicine.controller.common;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.IService;
import com.medicine.common.result.Result;
import com.medicine.pojo.entity.IdentifiableEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 统一提供基础新增、按 ID 查询、分页、修改和删除接口。
 * 复杂业务动作仍应在各领域 Controller/Service 中单独实现。
 */
public abstract class BaseCrudController<T extends IdentifiableEntity> {

    private static final long MAX_PAGE_SIZE = 100L;

    private final IService<T> service;

    protected BaseCrudController(IService<T> service) {
        this.service = service;
    }

    @PostMapping
    public Result<T> create(@RequestBody T entity) {
        entity.setId(null);
        return service.save(entity) ? Result.success(entity) : Result.error("新增失败");
    }

    @GetMapping("/{id}")
    public Result<T> getById(@PathVariable Long id) {
        T entity = service.getById(id);
        return entity == null ? Result.error("数据不存在") : Result.success(entity);
    }

    @GetMapping("/page")
    public Result<IPage<T>> page(
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "20") long size) {
        long safeCurrent = Math.max(current, 1L);
        long safeSize = Math.min(Math.max(size, 1L), MAX_PAGE_SIZE);
        return Result.success(service.page(new Page<T>(safeCurrent, safeSize)));
    }

    @PutMapping("/{id}")
    public Result<T> update(@PathVariable Long id, @RequestBody T entity) {
        if (service.getById(id) == null) {
            return Result.error("数据不存在");
        }
        entity.setId(id);
        return service.updateById(entity) ? Result.success(service.getById(id)) : Result.error("修改失败");
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        if (service.getById(id) == null) {
            return Result.error("数据不存在");
        }
        return service.removeById(id) ? Result.success() : Result.error("删除失败");
    }
}
