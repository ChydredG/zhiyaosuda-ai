package com.medicine.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.medicine.common.exception.BusinessException;
import com.medicine.mapper.UserAddressMapper;
import com.medicine.pojo.dto.UserAddressDTO;
import com.medicine.pojo.entity.UserAddress;
import com.medicine.pojo.vo.UserAddressItemVO;
import com.medicine.service.UserAddressService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class UserAddressServiceImpl extends ServiceImpl<UserAddressMapper, UserAddress> implements UserAddressService {

    private final UserAddressMapper addressMapper;

    public UserAddressServiceImpl(UserAddressMapper addressMapper) {
        this.addressMapper = addressMapper;
    }

    @Override
    public List<UserAddressItemVO> listByUserId(Long userId) {
        return addressMapper.selectList(new LambdaQueryWrapper<UserAddress>()
                        .eq(UserAddress::getUserId, userId)
                        .orderByDesc(UserAddress::getIsDefault)
                        .orderByDesc(UserAddress::getUpdateTime)
                        .orderByDesc(UserAddress::getId)).stream()
                .map(this::toVo)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public UserAddressItemVO create(Long userId, UserAddressDTO dto) {
        addressMapper.selectIdsForUpdate(userId);
        long addressCount = addressMapper.selectCount(new LambdaQueryWrapper<UserAddress>()
                .eq(UserAddress::getUserId, userId));
        boolean makeDefault = addressCount == 0 || Integer.valueOf(1).equals(dto.getIsDefault());
        if (makeDefault) clearDefault(userId);
        UserAddress address = toEntity(userId, dto);
        address.setIsDefault(makeDefault ? 1 : 0);
        addressMapper.insert(address);
        return toVo(addressMapper.selectById(address.getId()));
    }

    @Override
    @Transactional
    public UserAddressItemVO update(Long userId, Long addressId, UserAddressDTO dto) {
        addressMapper.selectIdsForUpdate(userId);
        UserAddress existing = requireOwnedAddress(userId, addressId);
        boolean makeDefault = Integer.valueOf(1).equals(dto.getIsDefault());
        if (makeDefault) clearDefault(userId);
        UserAddress address = toEntity(userId, dto);
        address.setId(existing.getId());
        address.setIsDefault(makeDefault ? 1 : 0);
        int updated = addressMapper.update(address, new LambdaUpdateWrapper<UserAddress>()
                .eq(UserAddress::getId, addressId)
                .eq(UserAddress::getUserId, userId));
        if (updated != 1) throw addressNotFound();
        return toVo(addressMapper.selectById(addressId));
    }

    @Override
    @Transactional
    public void delete(Long userId, Long addressId) {
        addressMapper.selectIdsForUpdate(userId);
        UserAddress existing = requireOwnedAddress(userId, addressId);
        int deleted = addressMapper.delete(new LambdaQueryWrapper<UserAddress>()
                .eq(UserAddress::getId, addressId)
                .eq(UserAddress::getUserId, userId));
        if (deleted != 1) throw addressNotFound();
        if (Integer.valueOf(1).equals(existing.getIsDefault())) promoteLatestAddress(userId);
    }

    @Override
    @Transactional
    public UserAddressItemVO setDefault(Long userId, Long addressId) {
        addressMapper.selectIdsForUpdate(userId);
        UserAddress address = requireOwnedAddress(userId, addressId);
        if (!Integer.valueOf(1).equals(address.getIsDefault())) {
            clearDefault(userId);
            addressMapper.update(null, new LambdaUpdateWrapper<UserAddress>()
                    .set(UserAddress::getIsDefault, 1)
                    .eq(UserAddress::getId, addressId)
                    .eq(UserAddress::getUserId, userId));
        }
        return toVo(addressMapper.selectById(addressId));
    }

    private UserAddress requireOwnedAddress(Long userId, Long addressId) {
        UserAddress address = addressMapper.selectOne(new LambdaQueryWrapper<UserAddress>()
                .eq(UserAddress::getId, addressId)
                .eq(UserAddress::getUserId, userId));
        if (address == null) throw addressNotFound();
        return address;
    }

    private void clearDefault(Long userId) {
        addressMapper.update(null, new LambdaUpdateWrapper<UserAddress>()
                .set(UserAddress::getIsDefault, 0)
                .eq(UserAddress::getUserId, userId)
                .eq(UserAddress::getIsDefault, 1));
    }

    private void promoteLatestAddress(Long userId) {
        UserAddress replacement = addressMapper.selectOne(new LambdaQueryWrapper<UserAddress>()
                .eq(UserAddress::getUserId, userId)
                .orderByDesc(UserAddress::getUpdateTime)
                .orderByDesc(UserAddress::getId)
                .last("LIMIT 1"));
        if (replacement != null) {
            addressMapper.update(null, new LambdaUpdateWrapper<UserAddress>()
                    .set(UserAddress::getIsDefault, 1)
                    .eq(UserAddress::getId, replacement.getId())
                    .eq(UserAddress::getUserId, userId));
        }
    }

    private UserAddress toEntity(Long userId, UserAddressDTO dto) {
        UserAddress entity = new UserAddress();
        BeanUtils.copyProperties(dto, entity);
        entity.setUserId(userId);
        entity.setConsignee(dto.getConsignee().trim());
        entity.setPhone(dto.getPhone().trim());
        entity.setProvinceName(dto.getProvinceName().trim());
        entity.setCityName(dto.getCityName().trim());
        entity.setDistrictName(dto.getDistrictName().trim());
        entity.setDetail(dto.getDetail().trim());
        entity.setLabel(dto.getLabel() == null ? null : dto.getLabel().trim());
        return entity;
    }

    private UserAddressItemVO toVo(UserAddress entity) {
        UserAddressItemVO vo = new UserAddressItemVO();
        BeanUtils.copyProperties(entity, vo);
        return vo;
    }

    private BusinessException addressNotFound() {
        return new BusinessException("ADDRESS_NOT_FOUND", "收货地址不存在或无权操作");
    }
}
