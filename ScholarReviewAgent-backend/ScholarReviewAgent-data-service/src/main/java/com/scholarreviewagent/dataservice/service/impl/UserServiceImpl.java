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
import com.scholarreviewagent.common.id.IdPrefix;
import com.scholarreviewagent.common.security.JwtTokenProvider;
import com.scholarreviewagent.dataservice.domain.entity.UserAccount;
import com.scholarreviewagent.dataservice.dto.user.UserAccountCredentialUpdateDto;
import com.scholarreviewagent.dataservice.dto.user.UserProfileUpdateDto;
import com.scholarreviewagent.dataservice.mapper.UserAccountMapper;
import com.scholarreviewagent.dataservice.security.AccountStatus;
import com.scholarreviewagent.dataservice.service.TokenBlacklistService;
import com.scholarreviewagent.dataservice.service.UserService;
import com.scholarreviewagent.dataservice.vo.user.UserInfoVo;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

/**
 * 用户服务实现
 *
 * <p>负责根据网关注入的用户 ID 查询、更新用户基础信息和账户凭据</p>
 */
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    // 业务 ID 长度
    private static final int USER_ID_LENGTH = 23;

    /** 用户账号 Mapper */
    private final UserAccountMapper userAccountMapper;

    /** 密码编码器 */
    private final PasswordEncoder passwordEncoder;

    /** JWT Token 提供者 */
    private final JwtTokenProvider jwtTokenProvider;

    /** Token 黑名单服务 */
    private final TokenBlacklistService tokenBlacklistService;

    /**
     * 查询当前用户
     *
     * @param userIdHeader 网关注入的用户 ID Header
     * @return 用户基础信息 VO
     */
    @BusinessMethod
    @Override
    public UserInfoVo getCurrentUser(String userIdHeader) {
        String userId = parseUserId(userIdHeader);
        return BeanUtil.copyProperties(findUser(userId), UserInfoVo.class);
    }

    /**
     * 更新当前用户资料
     *
     * @param userIdHeader 网关注入的用户 ID Header
     * @param requestDto   用户资料更新请求 DTO
     * @return 更新后的用户基础信息 VO
     */
    @BusinessMethod
    @Override
    public UserInfoVo updateProfile(String userIdHeader, UserProfileUpdateDto requestDto) {
        String userId = parseUserId(userIdHeader);
        UserAccount user = findUser(userId);

        boolean changed = false;
        if (StrUtil.isNotBlank(requestDto.getDisplayName())) {
            user.setDisplayName(requestDto.getDisplayName());
            changed = true;
        }
        if (StrUtil.isNotBlank(requestDto.getEmail())) {
            user.setEmail(requestDto.getEmail());
            changed = true;
        }

        if (changed) {
            user.setUpdatedAt(OffsetDateTime.now(ZoneOffset.UTC));
            userAccountMapper.updateById(user);
        }

        return BeanUtil.copyProperties(user, UserInfoVo.class);
    }

    /**
     * 更新当前用户账户名与密码
     *
     * <p>成功后撤销当前 Token，用户需要使用新凭据重新登录</p>
     *
     * @param userIdHeader  网关注入的用户 ID Header
     * @param authorization Authorization 请求头
     * @param requestDto    账户凭据更新请求 DTO
     * @return 更新后的用户基础信息 VO
     */
    @BusinessMethod
    @Override
    public UserInfoVo updateAccountCredential(String userIdHeader,
                                              String authorization,
                                              UserAccountCredentialUpdateDto requestDto) {
        String userId = parseUserId(userIdHeader);
        Claims claims = parseAccessToken(authorization);
        UserAccount user = findUser(userId);

        ensureActive(user);
        ensureCurrentPasswordMatches(requestDto.getCurrentPassword(), user.getPasswordHash());

        boolean changed = false;
        if (StrUtil.isNotBlank(requestDto.getNewUsername())
                && !StrUtil.equals(requestDto.getNewUsername(), user.getUsername())) {
            ensureNewUsernameAvailable(requestDto.getNewUsername(), user.getId());
            user.setUsername(requestDto.getNewUsername());
            changed = true;
        }

        if (StrUtil.isNotBlank(requestDto.getNewPassword())) {
            ensureNewPasswordDifferent(requestDto.getNewPassword(), user.getPasswordHash());
            user.setPasswordHash(passwordEncoder.encode(requestDto.getNewPassword()));
            changed = true;
        }

        if (!changed) {
            throw new BizException(CommonErrorCode.VALIDATION_FAILED.getCode(),
                    UserErrorMessage.NO_CREDENTIAL_TO_UPDATE.getErrorMessage());
        }

        user.setUpdatedAt(OffsetDateTime.now(ZoneOffset.UTC));
        userAccountMapper.updateById(user);
        revokeCurrentToken(claims);

        return BeanUtil.copyProperties(user, UserInfoVo.class);
    }

    /**
     * 根据 ID 查询用户
     *
     * @param userId 用户 ID
     * @return 用户账号实体
     */
    private UserAccount findUser(String userId) {
        UserAccount user = userAccountMapper.selectById(userId);
        if (user == null) {
            throw new BizException(CommonErrorCode.NOT_FOUND.getCode(), UserErrorMessage.USER_NOT_FOUND.getErrorMessage());
        }
        return user;
    }

    /**
     * 校验账号状态
     *
     * @param user 用户账号实体
     */
    private void ensureActive(UserAccount user) {
        if (!AccountStatus.ACTIVE.getValue().equals(user.getStatus())) {
            throw new BizException(CommonErrorCode.FORBIDDEN.getCode(), AuthErrorMessage.ACCOUNT_DISABLED.getErrorMessage());
        }
    }

    /**
     * 校验当前密码
     *
     * @param currentPassword 当前密码明文
     * @param passwordHash    当前密码哈希
     */
    private void ensureCurrentPasswordMatches(String currentPassword, String passwordHash) {
        if (StrUtil.isBlank(passwordHash) || !passwordEncoder.matches(currentPassword, passwordHash)) {
            throw new BizException(CommonErrorCode.UNAUTHORIZED.getCode(),
                    UserErrorMessage.CURRENT_PASSWORD_INCORRECT.getErrorMessage());
        }
    }

    /**
     * 校验新账户名是否可用
     *
     * @param newUsername 新账户名
     * @param userId      当前用户 ID
     */
    private void ensureNewUsernameAvailable(String newUsername, String userId) {
        LambdaQueryWrapper<UserAccount> queryWrapper = Wrappers.lambdaQuery(UserAccount.class);
        queryWrapper.eq(UserAccount::getUsername, newUsername);
        queryWrapper.ne(UserAccount::getId, userId);

        if (userAccountMapper.selectOne(queryWrapper) != null) {
            throw new BizException(CommonErrorCode.CONFLICT.getCode(),
                    UserErrorMessage.NEW_USERNAME_EXISTS.getErrorMessage());
        }
    }

    /**
     * 校验新密码是否与原密码不同
     *
     * @param newPassword  新密码明文
     * @param passwordHash 当前密码哈希
     */
    private void ensureNewPasswordDifferent(String newPassword, String passwordHash) {
        if (StrUtil.isNotBlank(passwordHash) && passwordEncoder.matches(newPassword, passwordHash)) {
            throw new BizException(CommonErrorCode.VALIDATION_FAILED.getCode(),
                    UserErrorMessage.NEW_PASSWORD_SAME_AS_OLD.getErrorMessage());
        }
    }

    /**
     * 解析 Authorization 请求头中的 Token
     *
     * @param authorization Authorization 请求头
     * @return Token Claims
     */
    private Claims parseAccessToken(String authorization) {
        if (StrUtil.isBlank(authorization)
                || !StrUtil.startWithIgnoreCase(authorization, AuthConstant.BEARER_PREFIX.getValue())) {
            throw invalidTokenException(AuthErrorMessage.TOKEN_INLEGAL_ERROR);
        }

        String token = StrUtil.trim(authorization.substring(AuthConstant.BEARER_PREFIX.getValue().length()));
        try {
            return jwtTokenProvider.parseClaims(token);
        } catch (ExpiredJwtException exception) {
            throw invalidTokenException(AuthErrorMessage.TOKEN_EXPIRE_ERROR);
        } catch (JwtException | IllegalArgumentException exception) {
            throw invalidTokenException(AuthErrorMessage.TOKEN_INLEGAL_ERROR);
        }
    }

    /**
     * 撤销当前 Token
     *
     * @param claims 当前 Token Claims
     */
    private void revokeCurrentToken(Claims claims) {
        String jti = claims.getId();
        if (StrUtil.isBlank(jti) || claims.getExpiration() == null) {
            throw invalidTokenException(AuthErrorMessage.TOKEN_INLEGAL_ERROR);
        }

        long ttlSeconds = (claims.getExpiration().getTime() - System.currentTimeMillis()) / 1000;
        if (ttlSeconds <= 0) {
            throw invalidTokenException(AuthErrorMessage.TOKEN_EXPIRE_ERROR);
        }

        tokenBlacklistService.revoke(jti, ttlSeconds);
    }

    /**
     * 解析用户 ID Header
     *
     * @param userIdHeader 网关注入的用户 ID Header
     * @return 用户 ID
     */
    private String parseUserId(String userIdHeader) {
        if (StrUtil.isBlank(userIdHeader)
                || userIdHeader.length() != USER_ID_LENGTH
                || !StrUtil.isNumeric(userIdHeader)
                || !StrUtil.startWith(userIdHeader, IdPrefix.USER_ACCOUNT.getPrefix())) {
            throw new BizException(CommonErrorCode.UNAUTHORIZED.getCode(), UserErrorMessage.USER_CONTEXT_INVALID.getErrorMessage());
        }
        return userIdHeader;
    }

    /**
     * 构建 Token 无效业务异常
     *
     * @param errorMessage 认证错误信息
     * @return 业务异常
     */
    private BizException invalidTokenException(AuthErrorMessage errorMessage) {
        return new BizException(CommonErrorCode.UNAUTHORIZED.getCode(), errorMessage.getErrorMessage());
    }
}
