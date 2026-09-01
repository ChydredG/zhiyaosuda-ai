package com.medicine.service.impl;

import com.medicine.common.exception.BusinessException;
import com.medicine.common.exception.UnauthorizedException;
import com.medicine.pojo.entity.UserAccount;
import com.medicine.pojo.vo.UserAccountVO;
import com.medicine.pojo.vo.UserLoginVO;
import com.medicine.service.SmsCodeService;
import com.medicine.service.UserAccountService;
import com.medicine.service.UserAuthService;
import com.medicine.service.UserTokenService;
import org.springframework.beans.BeanUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class UserAuthServiceImpl implements UserAuthService {

    private final SmsCodeService smsCodeService;
    private final UserAccountService userAccountService;
    private final UserTokenService userTokenService;

    public UserAuthServiceImpl(SmsCodeService smsCodeService,
                               UserAccountService userAccountService,
                               UserTokenService userTokenService) {
        this.smsCodeService = smsCodeService;
        this.userAccountService = userAccountService;
        this.userTokenService = userTokenService;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserLoginVO loginBySms(String phone, String code) {
        smsCodeService.verifyLoginCode(phone, code);
        UserAccount user = userAccountService.lambdaQuery().eq(UserAccount::getPhone, phone).one();
        if (user == null) {
            user = createUser(phone);
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException("USER_DISABLED", "当前账号已被停用或注销");
        }
        user.setLastLoginTime(LocalDateTime.now());
        userAccountService.updateById(user);
        String token = userTokenService.createToken(user.getId());
        return UserLoginVO.builder()
                .token(token)
                .expiresIn(userTokenService.getExpiresInSeconds())
                .user(toVo(user))
                .build();
    }

    @Override
    public UserAccountVO getCurrentUser(Long userId) {
        UserAccount user = userAccountService.getById(userId);
        if (user == null || user.getStatus() == null || user.getStatus() != 1) {
            throw new UnauthorizedException("登录状态已失效，请重新登录");
        }
        return toVo(user);
    }

    private UserAccount createUser(String phone) {
        UserAccount user = UserAccount.builder()
                .phone(phone)
                .nickname("手机用户" + phone.substring(7))
                .gender(0)
                .status(1)
                .build();
        try {
            if (!userAccountService.save(user)) {
                throw new BusinessException("USER_REGISTER_FAILED", "用户注册失败");
            }
            return user;
        } catch (DuplicateKeyException exception) {
            UserAccount existing = userAccountService.lambdaQuery().eq(UserAccount::getPhone, phone).one();
            if (existing == null) {
                throw exception;
            }
            return existing;
        }
    }

    private UserAccountVO toVo(UserAccount user) {
        UserAccountVO vo = new UserAccountVO();
        BeanUtils.copyProperties(user, vo);
        return vo;
    }
}
