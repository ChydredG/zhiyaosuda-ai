package com.medicine.pojo.entity;

/**
 * 为通用 CRUD 控制器提供统一主键访问能力。
 */
public interface IdentifiableEntity {

    Long getId();

    void setId(Long id);
}
