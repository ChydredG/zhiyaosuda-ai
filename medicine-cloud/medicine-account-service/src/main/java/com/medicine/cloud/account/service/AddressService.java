package com.medicine.cloud.account.service;

import com.medicine.cloud.account.entity.UserAddressEntity;
import com.medicine.cloud.account.mapper.UserAccountMapper;
import com.medicine.cloud.account.mapper.UserAddressMapper;
import com.medicine.cloud.account.vo.AddressView;
import com.medicine.cloud.common.exception.BusinessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class AddressService {
    private final UserAccountMapper userMapper;
    private final UserAddressMapper addressMapper;

    public AddressService(UserAccountMapper userMapper, UserAddressMapper addressMapper) {
        this.userMapper = userMapper;
        this.addressMapper = addressMapper;
    }

    public List<AddressView> list(Long userId) {
        List<AddressView> result = new ArrayList<AddressView>();
        for (UserAddressEntity entity : addressMapper.selectByUserId(userId)) result.add(toView(entity));
        return result;
    }

    @Transactional
    public AddressView create(Long userId, AddressCommand command) {
        lockUser(userId);
        boolean first = addressMapper.countByUserId(userId) == 0;
        if (first || command.isDefault()) addressMapper.clearDefault(userId);
        UserAddressEntity address = new UserAddressEntity();
        address.setUserId(userId);
        copy(command, address);
        address.setIsDefault(first || command.isDefault() ? 1 : 0);
        addressMapper.insert(address);
        return toView(getOwned(userId, address.getId()));
    }

    @Transactional
    public AddressView update(Long userId, Long addressId, AddressCommand command) {
        lockUser(userId);
        UserAddressEntity address = getOwned(userId, addressId);
        if (command.isDefault()) addressMapper.clearDefault(userId);
        copy(command, address);
        address.setIsDefault(command.isDefault() ? 1 : 0);
        addressMapper.updateById(address);
        return toView(getOwned(userId, addressId));
    }

    @Transactional
    public void delete(Long userId, Long addressId) {
        lockUser(userId);
        UserAddressEntity existing = getOwned(userId, addressId);
        addressMapper.softDeleteOwned(userId, addressId);
        if (Integer.valueOf(1).equals(existing.getIsDefault())) {
            Long nextId = addressMapper.selectMostRecentId(userId);
            if (nextId != null) addressMapper.markDefault(nextId);
        }
    }

    @Transactional
    public AddressView setDefault(Long userId, Long addressId) {
        lockUser(userId);
        getOwned(userId, addressId);
        addressMapper.clearDefault(userId);
        addressMapper.markDefault(addressId);
        return toView(getOwned(userId, addressId));
    }

    private UserAddressEntity getOwned(Long userId, Long addressId) {
        UserAddressEntity address = addressMapper.selectOwned(userId, addressId);
        if (address == null) {
            throw new BusinessException("ADDRESS_NOT_FOUND", "地址不存在或不属于当前用户");
        }
        return address;
    }

    private void lockUser(Long userId) {
        if (userMapper.selectForUpdate(userId) == null) {
            throw new BusinessException("ACCOUNT_NOT_FOUND", "用户不存在");
        }
    }

    private void copy(AddressCommand command, UserAddressEntity address) {
        address.setConsignee(command.getConsignee());
        address.setPhone(command.getPhone());
        address.setProvinceName(command.getProvinceName());
        address.setCityName(command.getCityName());
        address.setDistrictName(command.getDistrictName());
        address.setDetail(command.getDetail());
        address.setLabel(command.getLabel());
    }

    private AddressView toView(UserAddressEntity entity) {
        AddressView view = new AddressView();
        view.setId(entity.getId());
        view.setConsignee(entity.getConsignee());
        view.setPhone(entity.getPhone());
        view.setProvinceName(entity.getProvinceName());
        view.setCityName(entity.getCityName());
        view.setDistrictName(entity.getDistrictName());
        view.setDetail(entity.getDetail());
        view.setLabel(entity.getLabel());
        view.setIsDefault(entity.getIsDefault());
        view.setCreateTime(entity.getCreateTime());
        view.setUpdateTime(entity.getUpdateTime());
        return view;
    }

    public static class AddressCommand {
        private String consignee;
        private String phone;
        private String provinceName;
        private String cityName;
        private String districtName;
        private String detail;
        private String label;
        private boolean isDefault;

        public String getConsignee() { return consignee; }
        public void setConsignee(String consignee) { this.consignee = consignee; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public String getProvinceName() { return provinceName; }
        public void setProvinceName(String provinceName) { this.provinceName = provinceName; }
        public String getCityName() { return cityName; }
        public void setCityName(String cityName) { this.cityName = cityName; }
        public String getDistrictName() { return districtName; }
        public void setDistrictName(String districtName) { this.districtName = districtName; }
        public String getDetail() { return detail; }
        public void setDetail(String detail) { this.detail = detail; }
        public String getLabel() { return label; }
        public void setLabel(String label) { this.label = label; }
        public boolean isDefault() { return isDefault; }
        public void setDefault(boolean aDefault) { isDefault = aDefault; }
    }
}
