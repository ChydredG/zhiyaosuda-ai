package com.medicine.controller.admin;

import com.medicine.controller.common.BaseCrudController;
import com.medicine.pojo.dto.AdminUserDTO;
import com.medicine.pojo.entity.AdminUser;
import com.medicine.pojo.vo.AdminUserVO;
import com.medicine.service.AdminUserService;
import org.springframework.beans.BeanUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/admin/admin-users")
public class AdminUserController extends BaseCrudController<AdminUser, AdminUserDTO, AdminUserVO> {

    private final AdminUserService service;
    private final PasswordEncoder passwordEncoder;

    public AdminUserController(AdminUserService service, PasswordEncoder passwordEncoder) {
        super(service, AdminUser.class, AdminUserVO.class);
        this.service = service;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @PostMapping
    public com.medicine.common.result.Result<AdminUserVO> create(@Valid @RequestBody AdminUserDTO dto) {
        if (!StringUtils.hasText(dto.getPassword())) {
            throw new IllegalArgumentException("新增管理员必须设置密码");
        }
        AdminUser entity = toEntity(dto);
        entity.setPasswordHash(passwordEncoder.encode(dto.getPassword()));
        if (!service.save(entity)) {
            return com.medicine.common.result.Result.error("新增失败");
        }
        return com.medicine.common.result.Result.success(toVo(service.getById(entity.getId())));
    }

    @Override
    @PutMapping("/{id}")
    public com.medicine.common.result.Result<AdminUserVO> update(@PathVariable Long id,
                                                                 @Valid @RequestBody AdminUserDTO dto) {
        if (service.getById(id) == null) {
            return com.medicine.common.result.Result.error("数据不存在");
        }
        AdminUser entity = toEntity(dto);
        entity.setId(id);
        if (StringUtils.hasText(dto.getPassword())) {
            entity.setPasswordHash(passwordEncoder.encode(dto.getPassword()));
        }
        if (!service.updateById(entity)) {
            return com.medicine.common.result.Result.error("修改失败");
        }
        return com.medicine.common.result.Result.success(toVo(service.getById(id)));
    }

    private AdminUser toEntity(AdminUserDTO dto) {
        AdminUser entity = new AdminUser();
        BeanUtils.copyProperties(dto, entity);
        return entity;
    }

    private AdminUserVO toVo(AdminUser entity) {
        AdminUserVO vo = new AdminUserVO();
        BeanUtils.copyProperties(entity, vo);
        return vo;
    }
}
