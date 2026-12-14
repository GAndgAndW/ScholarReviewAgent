package com.scholarreviewagent.dataservice.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.scholarreviewagent.common.exception.BizException;
import com.scholarreviewagent.common.security.JwtTokenProvider;
import com.scholarreviewagent.dataservice.domain.entity.UserAccount;
import com.scholarreviewagent.dataservice.dto.auth.LoginRequestDto;
import com.scholarreviewagent.dataservice.mapper.UserAccountMapper;
import com.scholarreviewagent.dataservice.security.AccountStatus;
import com.scholarreviewagent.dataservice.security.AuthErrorCode;
import com.scholarreviewagent.dataservice.service.AuthService;
import com.scholarreviewagent.dataservice.vo.auth.LoginResponseVo;
import com.scholarreviewagent.dataservice.vo.user.UserInfoVo;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 认证服务实现。
 *
 * <p>负责校验用户账号状态和密码，并在认证成功后签发 JWT。</p>
 */
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    /** 用户账号 Mapper。 */
    private final UserAccountMapper userAccountMapper;

    /** 密码编码器，用于校验 BCrypt 密码哈希。 */
    private final PasswordEncoder passwordEncoder;

    /** JWT Token 提供者，用于签发 Token。 */
    private final JwtTokenProvider jwtTokenProvider;

    /**
     * 用户登录。
     *
     * @param requestDto 登录请求 DTO
     * @return 登录响应 VO
     */
    @Override
    public LoginResponseVo login(LoginRequestDto requestDto) {
        LambdaQueryWrapper<UserAccount> queryWrapper = Wrappers.lambdaQuery(UserAccount.class);
        queryWrapper.eq(UserAccount::getUsername, requestDto.getUsername());
        UserAccount user = userAccountMapper.selectOne(queryWrapper);

        if (user == null) {
            throw new BizException(AuthErrorCode.INVALID_USERNAME_OR_PASSWORD.getCode(), "用户名或密码错误");
        }

        if (!AccountStatus.ACTIVE.getValue().equals(user.getStatus())) {
            throw new BizException(AuthErrorCode.ACCOUNT_DISABLED.getCode(), "账号已被禁用");
        }

        if (user.getPasswordHash() == null
                || !passwordEncoder.matches(requestDto.getPassword(), user.getPasswordHash())) {
            throw new BizException(AuthErrorCode.INVALID_USERNAME_OR_PASSWORD.getCode(), "用户名或密码错误");
        }

        String accessToken = jwtTokenProvider.createAccessToken(
                user.getId(),
                user.getUsername(),
                List.of(user.getRole()));

        UserInfoVo userInfo = UserInfoVo.builder()
                .id(user.getId())
                .username(user.getUsername())
                .displayName(user.getDisplayName())
                .email(user.getEmail())
                .role(user.getRole())
                .status(user.getStatus())
                .build();

        return LoginResponseVo.builder()
                .accessToken(accessToken)
                .tokenType(LoginResponseVo.TOKEN_TYPE_BEARER)
                .expiresIn(jwtTokenProvider.getExpirationSeconds())
                .userInfo(userInfo)
                .build();
    }
}
