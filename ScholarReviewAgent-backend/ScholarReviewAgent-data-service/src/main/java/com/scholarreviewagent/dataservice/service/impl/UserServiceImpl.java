package com.scholarreviewagent.dataservice.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import com.scholarreviewagent.common.constant.ErrorMessage.UserErrorMessage;
import com.scholarreviewagent.common.exception.BizException;
import com.scholarreviewagent.common.exception.CommonErrorCode;
import com.scholarreviewagent.dataservice.domain.entity.UserAccount;
import com.scholarreviewagent.dataservice.dto.user.UserProfileUpdateDto;
import com.scholarreviewagent.dataservice.mapper.UserAccountMapper;
import com.scholarreviewagent.dataservice.service.UserService;
import com.scholarreviewagent.dataservice.vo.user.UserInfoVo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 用户服务实现
 *
 * <p>负责根据网关注入的用户 ID 查询和更新当前用户基础信息</p>
 */
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    /** 用户账号 Mapper */
    private final UserAccountMapper userAccountMapper;

    /**
     * 查询当前用户
     *
     * @param userIdHeader 网关注入的用户 ID Header
     * @return 用户基础信息 VO
     */
    @Override
    public UserInfoVo getCurrentUser(String userIdHeader) {
        Long userId = parseUserId(userIdHeader);
        return BeanUtil.copyProperties(findUser(userId), UserInfoVo.class);
    }

    /**
     * 更新当前用户资料
     *
     * @param userIdHeader 网关注入的用户 ID Header
     * @param requestDto   用户资料更新请求 DTO
     * @return 更新后的用户基础信息 VO
     */
    @Override
    public UserInfoVo updateProfile(String userIdHeader, UserProfileUpdateDto requestDto) {
        Long userId = parseUserId(userIdHeader);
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
            user.setUpdatedAt(LocalDateTime.now());
            userAccountMapper.updateById(user);
        }

        return BeanUtil.copyProperties(user, UserInfoVo.class);
    }

    /**
     * 根据 ID 查询用户
     *
     * @param userId 用户 ID
     * @return 用户账号实体
     */
    private UserAccount findUser(Long userId) {
        UserAccount user = userAccountMapper.selectById(userId);
        if (user == null) {
            throw new BizException(CommonErrorCode.NOT_FOUND.getCode(), UserErrorMessage.USER_NOT_FOUND.getErrorMessage());
        }
        return user;
    }

    /**
     * 解析用户 ID Header
     *
     * @param userIdHeader 网关注入的用户 ID Header
     * @return 用户 ID
     */
    private Long parseUserId(String userIdHeader) {
        if (StrUtil.isBlank(userIdHeader) || !NumberUtil.isLong(userIdHeader)) {
            throw new BizException(CommonErrorCode.UNAUTHORIZED.getCode(), UserErrorMessage.USER_CONTEXT_INVALID.getErrorMessage());
        }
        return NumberUtil.parseLong(userIdHeader);
    }
}
