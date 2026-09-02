package com.medicine.controller.common;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.IService;
import com.medicine.common.exception.BusinessException;
import com.medicine.common.result.Result;
import com.medicine.pojo.entity.IdentifiableEntity;
import com.medicine.pojo.vo.PageVO;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 为尚未完成专用业务规则的管理资源提供只读查询。
 *
 * 订单、购物车、地址和 AI 会话等数据不能通过通用 CRUD 任意写入；对应写操作应在
 * 业务闭环实现时使用专用 DTO、鉴权、状态机和事务接口。
 */
public abstract class BaseReadOnlyController<E extends IdentifiableEntity, V> {

    private static final long MAX_PAGE_SIZE = 100L;

    private final IService<E> service;
    private final Class<V> voClass;

    protected BaseReadOnlyController(IService<E> service, Class<V> voClass) {
        this.service = service;
        this.voClass = voClass;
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

    private V toVo(E entity) {
        V vo = BeanUtils.instantiateClass(voClass);
        BeanUtils.copyProperties(entity, vo);
        return vo;
    }
}
