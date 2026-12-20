package com.scholarreviewagent.dataservice.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.scholarreviewagent.common.annotation.BusinessMethod;
import com.scholarreviewagent.common.constant.AuthConstant;
import com.scholarreviewagent.common.constant.ErrorMessage.AuthErrorMessage;
import com.scholarreviewagent.common.constant.ErrorMessage.UserErrorMessage;
import com.scholarreviewagent.common.exception.BizException;
import com.scholarreviewagent.common.exception.CommonErrorCode;
import com.scholarreviewagent.common.id.BusinessIdGenerator;
import com.scholarreviewagent.common.id.IdPrefix;
import com.scholarreviewagent.common.security.JwtTokenProvider;
import com.scholarreviewagent.dataservice.domain.entity.UserAccount;
import com.scholarreviewagent.dataservice.dto.auth.LoginRequestDto;
import com.scholarreviewagent.dataservice.dto.auth.RegisterRequestDto;
import com.scholarreviewagent.dataservice.mapper.UserAccountMapper;
import com.scholarreviewagent.dataservice.security.AccountStatus;
import com.scholarreviewagent.dataservice.security.AuthErrorCode;
import com.scholarreviewagent.dataservice.service.AuthService;
import com.scholarreviewagent.dataservice.service.TokenBlacklistService;
import com.scholarreviewagent.dataservice.vo.auth.LoginResponseVo;
import com.scholarreviewagent.dataservice.vo.auth.LogoutResponseVo;
import com.scholarreviewagent.dataservice.vo.user.UserInfoVo;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Date;
import java.util.List;

/**
 * 认证服务实现
 *
 * <p>负责用户注册、账号状态和密码校验，签发 JWT，并将登出 Token 写入 Redis 黑名单</p>
 */
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    // 新用户默认角色
    private static final String DEFAULT_USER_ROLE = "USER";

    /** 用户账号 Mapper */
    private final UserAccountMapper userAccountMapper;

    /** 密码编码器，用于校验 BCrypt 密码哈希 */
    private final PasswordEncoder passwordEncoder;

    /** JWT Token 提供者，用于签发和解析 Token */
    private final JwtTokenProvider jwtTokenProvider;

    /** Token 黑名单服务 */
    private final TokenBlacklistService tokenBlacklistService;

    /** 业务 ID 生成器 */
    private final BusinessIdGenerator businessIdGenerator;

    /**
     * 用户注册
     *
     * <p>只创建用户账号，不签发 Token，注册成功后用户需要调用登录接口获取 Token</p>
     *
     * @param requestDto 注册请求 DTO
     * @return 用户基础信息 VO
     */
    @BusinessMethod
    @Override
    public UserInfoVo register(RegisterRequestDto requestDto) {
        // TODO 2026-12-19 后续补充注册接口限流与验证码能力
        // TODO 2026-12-19 后续补充邮箱验证能力
        // TODO 2026-12-19 后续补充注册开关与审计日志

        String username = StrUtil.trim(requestDto.getUsername());
        ensureUsernameAvailable(username);

        UserAccount user = new UserAccount();
        user.setId(businessIdGenerator.nextId(IdPrefix.USER_ACCOUNT));
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(requestDto.getPassword()));
        user.setDisplayName(StrUtil.isBlank(requestDto.getDisplayName()) ? username : requestDto.getDisplayName());
        user.setEmail(StrUtil.isBlank(requestDto.getEmail()) ? null : requestDto.getEmail());
        user.setRole(DEFAULT_USER_ROLE);
        user.setStatus(AccountStatus.ACTIVE.getValue());

        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        user.setCreatedAt(now);
        user.setUpdatedAt(now);

        try {
            userAccountMapper.insert(user);
        } catch (DuplicateKeyException exception) {
            throw new BizException(CommonErrorCode.CONFLICT.getCode(),
                    UserErrorMessage.USERNAME_ALREADY_EXISTS.getErrorMessage());
        }

        return BeanUtil.copyProperties(user, UserInfoVo.class);
    }

    /**
     * 用户登录
     *
     * @param requestDto 登录请求 DTO
     * @return 登录响应 VO
     */
    @BusinessMethod
    @Override
    public LoginResponseVo login(LoginRequestDto requestDto) {
        LambdaQueryWrapper<UserAccount> queryWrapper = Wrappers.lambdaQuery(UserAccount.class);
        queryWrapper.eq(UserAccount::getUsername, requestDto.getUsername());
        UserAccount user = userAccountMapper.selectOne(queryWrapper);

        if (user == null) {
            throw buildAuthException(AuthErrorCode.INVALID_USERNAME_OR_PASSWORD.getCode(),
                    AuthErrorMessage.INVALID_USERNAME_OR_PASSWORD);
        }

        if (!AccountStatus.ACTIVE.getValue().equals(user.getStatus())) {
            throw buildAuthException(AuthErrorCode.ACCOUNT_DISABLED.getCode(),
                    AuthErrorMessage.ACCOUNT_DISABLED);
        }

        if (user.getPasswordHash() == null
                || !passwordEncoder.matches(requestDto.getPassword(), user.getPasswordHash())) {
            throw buildAuthException(AuthErrorCode.INVALID_USERNAME_OR_PASSWORD.getCode(),
                    AuthErrorMessage.INVALID_USERNAME_OR_PASSWORD);
        }

        String accessToken = jwtTokenProvider.createAccessToken(
                user.getId(),
                user.getUsername(),
                List.of(user.getRole()));

        UserInfoVo userInfo = BeanUtil.copyProperties(user, UserInfoVo.class);

        return LoginResponseVo.builder()
                .accessToken(accessToken)
                .tokenType(LoginResponseVo.TOKEN_TYPE_BEARER)
                .expiresIn(jwtTokenProvider.getExpirationSeconds())
                .userInfo(userInfo)
                .build();
    }

    /**
     * 用户登出
     *
     * <p>仅将当前 Token 写入黑名单，不删除任何用户业务数据或模型会话历史</p>
     *
     * @param authorization Authorization 请求头
     * @return 登出响应 VO
     */
    @BusinessMethod
    @Override
    public LogoutResponseVo logout(String authorization) {
        String token = resolveToken(authorization);
        if (StrUtil.isBlank(token)) {
            throw buildTokenException(AuthErrorMessage.TOKEN_INLEGAL_ERROR);
        }

        Claims claims;
        try {
            claims = jwtTokenProvider.parseClaims(token);
        } catch (ExpiredJwtException exception) {
            throw buildTokenException(AuthErrorMessage.TOKEN_EXPIRE_ERROR);
        } catch (JwtException | IllegalArgumentException exception) {
            throw buildTokenException(AuthErrorMessage.TOKEN_INLEGAL_ERROR);
        }

        String jti = claims.getId();
        Date expiration = claims.getExpiration();

        if (StrUtil.isBlank(jti) || expiration == null) {
            throw buildTokenException(AuthErrorMessage.TOKEN_INLEGAL_ERROR);
        }

        long ttlSeconds = (expiration.getTime() - System.currentTimeMillis()) / 1000;
        if (ttlSeconds <= 0) {
            throw buildTokenException(AuthErrorMessage.TOKEN_EXPIRE_ERROR);
        }

        tokenBlacklistService.revoke(jti, ttlSeconds);
        return LogoutResponseVo.builder().loggedOut(true).build();
    }

    /**
     * 从 Authorization 请求头中提取 Token
     *
     * @param authorization Authorization 请求头
     * @return Token 字符串，格式不合法时返回 null
     */
    private String resolveToken(String authorization) {
        if (StrUtil.isBlank(authorization)
                || !StrUtil.startWithIgnoreCase(authorization, AuthConstant.BEARER_PREFIX.getValue())) {
            return null;
        }
        return StrUtil.trim(authorization.substring(AuthConstant.BEARER_PREFIX.getValue().length()));
    }

    /**
     * 校验账户名是否可用
     *
     * @param username 账户名
     */
    private void ensureUsernameAvailable(String username) {
        LambdaQueryWrapper<UserAccount> queryWrapper = Wrappers.lambdaQuery(UserAccount.class);
        queryWrapper.eq(UserAccount::getUsername, username);

        if (userAccountMapper.selectCount(queryWrapper) > 0) {
            throw new BizException(CommonErrorCode.CONFLICT.getCode(),
                    UserErrorMessage.USERNAME_ALREADY_EXISTS.getErrorMessage());
        }
    }

    /**
     * 构建 Token 认证异常
     *
     * @param errorMessage 认证错误信息
     * @return 业务异常
     */
    private BizException buildTokenException(AuthErrorMessage errorMessage) {
        return buildAuthException(CommonErrorCode.UNAUTHORIZED.getCode(), errorMessage);
    }

    /**
     * 构建认证业务异常
     *
     * @param code         业务错误码
     * @param errorMessage 认证错误信息
     * @return 业务异常
     */
    private BizException buildAuthException(String code, AuthErrorMessage errorMessage) {
        return new BizException(code, errorMessage.getErrorMessage());
    }

}
