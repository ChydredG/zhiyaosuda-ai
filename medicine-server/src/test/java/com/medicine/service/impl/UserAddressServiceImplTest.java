package com.medicine.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.medicine.common.exception.BusinessException;
import com.medicine.mapper.UserAddressMapper;
import com.medicine.pojo.dto.UserAddressDTO;
import com.medicine.pojo.entity.UserAddress;
import com.medicine.pojo.vo.UserAddressItemVO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserAddressServiceImplTest {

    @Mock
    private UserAddressMapper addressMapper;

    private UserAddressServiceImpl service;

    @BeforeEach
    void setUp() {
        initTableInfo(UserAddress.class);
        service = new UserAddressServiceImpl(addressMapper);
    }

    @Test
    void shouldMakeFirstAddressDefaultWithoutAcceptingClientUserId() {
        when(addressMapper.selectIdsForUpdate(7L)).thenReturn(Collections.emptyList());
        when(addressMapper.selectCount(any(Wrapper.class))).thenReturn(0L);
        doAnswer(invocation -> {
            UserAddress address = invocation.getArgument(0);
            address.setId(11L);
            return 1;
        }).when(addressMapper).insert(any(UserAddress.class));
        when(addressMapper.selectById(11L)).thenReturn(UserAddress.builder()
                .id(11L).userId(7L).consignee("张三").phone("13800138000")
                .provinceName("广东省").cityName("深圳市").districtName("南山区")
                .detail("科技园 1 号").isDefault(1).build());

        UserAddressItemVO result = service.create(7L, addressDto(0));

        assertEquals(11L, result.getId());
        assertEquals(1, result.getIsDefault());
        verify(addressMapper).update(isNull(), any(Wrapper.class));
    }

    @Test
    void shouldRejectAddressOwnedByAnotherUser() {
        when(addressMapper.selectIdsForUpdate(7L)).thenReturn(Collections.singletonList(1L));
        when(addressMapper.selectOne(any(Wrapper.class))).thenReturn(null);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.setDefault(7L, 99L));

        assertEquals("ADDRESS_NOT_FOUND", exception.getCode());
    }

    private UserAddressDTO addressDto(int isDefault) {
        return UserAddressDTO.builder()
                .consignee(" 张三 ")
                .phone("13800138000")
                .provinceName("广东省")
                .cityName("深圳市")
                .districtName("南山区")
                .detail("科技园 1 号")
                .label("家")
                .isDefault(isDefault)
                .build();
    }

    private void initTableInfo(Class<?> entityClass) {
        MybatisConfiguration configuration = new MybatisConfiguration();
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, entityClass.getName());
        assistant.setCurrentNamespace(entityClass.getName());
        TableInfoHelper.initTableInfo(assistant, entityClass);
    }
}
