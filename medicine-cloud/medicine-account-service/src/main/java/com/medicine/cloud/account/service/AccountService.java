package com.medicine.cloud.account.service;

import com.medicine.cloud.account.dto.RiderCommand;
import com.medicine.cloud.account.entity.AdminUserEntity;
import com.medicine.cloud.account.entity.RiderAccountEntity;
import com.medicine.cloud.account.entity.UserAccountEntity;
import com.medicine.cloud.account.entity.UserAddressEntity;
import com.medicine.cloud.account.mapper.AdminUserMapper;
import com.medicine.cloud.account.mapper.RiderAccountMapper;
import com.medicine.cloud.account.mapper.UserAccountMapper;
import com.medicine.cloud.account.mapper.UserAddressMapper;
import com.medicine.cloud.account.vo.AdminAccountView;
import com.medicine.cloud.account.vo.RiderAccountView;
import com.medicine.cloud.account.vo.UserAccountView;
import com.medicine.cloud.common.exception.BusinessException;
import com.medicine.cloud.contract.account.AddressSnapshot;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class AccountService {
    private final UserAccountMapper userMapper;
    private final AdminUserMapper adminMapper;
    private final RiderAccountMapper riderMapper;
    private final UserAddressMapper addressMapper;
    private final SmsCodeService smsCodeService;
    private final TokenService tokenService;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public AccountService(UserAccountMapper userMapper, AdminUserMapper adminMapper,
                          RiderAccountMapper riderMapper, UserAddressMapper addressMapper,
                          SmsCodeService smsCodeService, TokenService tokenService) {
        this.userMapper = userMapper;
        this.adminMapper = adminMapper;
        this.riderMapper = riderMapper;
        this.addressMapper = addressMapper;
        this.smsCodeService = smsCodeService;
        this.tokenService = tokenService;
    }

    @Transactional
    public Map<String, Object> userLogin(String phone, String code) {
        smsCodeService.verify(phone, code);
        UserAccountEntity user = userMapper.selectByPhone(phone);
        if (user == null) {
            user = new UserAccountEntity();
            user.setPhone(phone);
            user.setNickname("手机用户" + phone.substring(phone.length() - 4));
            user.setStatus(1);
            userMapper.insert(user);
        }
        requireEnabled(user.getStatus(), "用户");
        userMapper.touchLogin(user.getId());
        return loginResponse("user", user.getId(), toView(user));
    }

    @Transactional
    public Map<String, Object> adminLogin(String username, String password) {
        AdminUserEntity admin = adminMapper.selectByUsername(username);
        if (admin == null || !passwordEncoder.matches(password, admin.getPasswordHash())) {
            throw new BusinessException("ADMIN_LOGIN_FAILED", "管理员账号或密码错误");
        }
        requireEnabled(admin.getStatus(), "管理员");
        adminMapper.touchLogin(admin.getId());
        return loginResponse("admin", admin.getId(), toView(admin));
    }

    @Transactional
    public Map<String, Object> riderLogin(String phone, String code) {
        smsCodeService.verify(phone, code);
        RiderAccountEntity rider = riderMapper.selectByPhone(phone);
        if (rider == null) {
            throw new BusinessException("RIDER_NOT_REGISTERED", "该手机号尚未登记为骑手");
        }
        requireEnabled(rider.getStatus(), "骑手");
        riderMapper.touchLogin(rider.getId());
        return loginResponse("rider", rider.getId(), toView(rider));
    }

    public UserAccountView currentUser(Long id) {
        UserAccountEntity user = userMapper.selectActiveById(id);
        if (user == null) throw accountNotFound();
        requireEnabled(user.getStatus(), "用户");
        return toView(user);
    }

    public AdminAccountView currentAdmin(Long id) {
        AdminUserEntity admin = adminMapper.selectActiveById(id);
        if (admin == null) throw accountNotFound();
        requireEnabled(admin.getStatus(), "管理员");
        return toView(admin);
    }

    public RiderAccountView currentRider(Long id) {
        RiderAccountEntity rider = riderMapper.selectActiveById(id);
        if (rider == null) throw accountNotFound();
        requireEnabled(rider.getStatus(), "骑手");
        return toView(rider);
    }

    public AddressSnapshot addressSnapshot(Long userId, Long addressId) {
        UserAddressEntity address = addressMapper.selectOwned(userId, addressId);
        if (address == null) {
            throw new BusinessException("ADDRESS_NOT_FOUND", "收货地址不存在或不属于当前用户");
        }
        AddressSnapshot result = new AddressSnapshot();
        result.setAddressId(address.getId());
        result.setUserId(address.getUserId());
        result.setReceiverName(address.getConsignee());
        result.setReceiverPhone(address.getPhone());
        result.setFullAddress(address.getProvinceName() + address.getCityName()
                + address.getDistrictName() + address.getDetail());
        return result;
    }

    @Transactional
    public RiderAccountView saveRider(Long riderId, RiderCommand command) {
        RiderAccountEntity rider;
        if (riderId == null) {
            rider = new RiderAccountEntity();
            rider.setName(command.getName());
            rider.setPhone(command.getPhone());
            rider.setAvatarUrl(command.getAvatarUrl());
            rider.setStatus(command.getStatus() == null ? 1 : command.getStatus());
            riderMapper.insert(rider);
        } else {
            rider = riderMapper.selectActiveById(riderId);
            if (rider == null) throw new BusinessException("RIDER_NOT_FOUND", "骑手不存在");
            rider.setName(command.getName());
            rider.setPhone(command.getPhone());
            rider.setAvatarUrl(command.getAvatarUrl());
            rider.setStatus(command.getStatus() == null ? 1 : command.getStatus());
            riderMapper.updateById(rider);
        }
        return toView(riderMapper.selectActiveById(rider.getId()));
    }

    public void deleteRider(Long riderId) {
        if (riderMapper.softDelete(riderId) != 1) {
            throw new BusinessException("RIDER_NOT_FOUND", "骑手不存在");
        }
    }

    public Map<String, Object> stats() {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("userCount", userMapper.countEnabled());
        result.put("enabledRiderCount", riderMapper.countEnabled());
        return result;
    }

    private Map<String, Object> loginResponse(String role, Long id, Object account) {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("token", tokenService.create(role, id));
        result.put("expiresIn", tokenService.ttl(role));
        result.put(role, account);
        return result;
    }

    private void requireEnabled(Integer status, String label) {
        if (!Integer.valueOf(1).equals(status)) {
            throw new BusinessException("ACCOUNT_DISABLED", label + "账号已被禁用");
        }
    }

    private BusinessException accountNotFound() {
        return new BusinessException("ACCOUNT_NOT_FOUND", "账号不存在或已删除");
    }

    private UserAccountView toView(UserAccountEntity entity) {
        UserAccountView view = new UserAccountView();
        view.setId(entity.getId());
        view.setPhone(entity.getPhone());
        view.setNickname(entity.getNickname());
        view.setAvatarUrl(entity.getAvatarUrl());
        view.setGender(entity.getGender());
        view.setBirthday(entity.getBirthday());
        view.setStatus(entity.getStatus());
        view.setLastLoginTime(entity.getLastLoginTime());
        return view;
    }

    private AdminAccountView toView(AdminUserEntity entity) {
        AdminAccountView view = new AdminAccountView();
        view.setId(entity.getId());
        view.setName(entity.getName());
        view.setUsername(entity.getUsername());
        view.setPhone(entity.getPhone());
        view.setEmail(entity.getEmail());
        view.setAvatarUrl(entity.getAvatarUrl());
        view.setStatus(entity.getStatus());
        view.setLastLoginTime(entity.getLastLoginTime());
        return view;
    }

    private RiderAccountView toView(RiderAccountEntity entity) {
        RiderAccountView view = new RiderAccountView();
        view.setId(entity.getId());
        view.setName(entity.getName());
        view.setPhone(entity.getPhone());
        view.setAvatarUrl(entity.getAvatarUrl());
        view.setStatus(entity.getStatus());
        view.setLastLoginTime(entity.getLastLoginTime());
        return view;
    }
}
