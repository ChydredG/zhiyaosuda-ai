package com.medicine.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.medicine.pojo.dto.UserAddressDTO;
import com.medicine.pojo.entity.UserAddress;
import com.medicine.pojo.vo.UserAddressItemVO;

import java.util.List;

public interface UserAddressService extends IService<UserAddress> {
    List<UserAddressItemVO> listByUserId(Long userId);

    UserAddressItemVO create(Long userId, UserAddressDTO dto);

    UserAddressItemVO update(Long userId, Long addressId, UserAddressDTO dto);

    void delete(Long userId, Long addressId);

    UserAddressItemVO setDefault(Long userId, Long addressId);
}
