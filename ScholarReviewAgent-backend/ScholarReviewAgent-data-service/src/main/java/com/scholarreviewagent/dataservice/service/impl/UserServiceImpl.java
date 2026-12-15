package com.scholarreviewagent.dataservice.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import com.scholarreviewagent.common.constant.ErrorMessage.UserErrorMessage;
import com.scholarreviewagent.common.exception.BizException;
import com.scholarreviewagent.common.exception.CommonErrorCode;
import com.scholarreviewagent.dataservice.domain.entity.UserAccount;
import com.scholarreviewagent.dataservice.mapper.UserAccountMapper;
import com.scholarreviewagent.dataservice.service.UserService;
import com.scholarreviewagent.dataservice.vo.user.UserInfoVo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 用户服务实现
 *
 * <p>负责根据网关注入的用户 ID 查询当前用户基础信息</p>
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
        UserAccount user = userAccountMapper.selectById(userId);

        if (user == null) {
            throw new BizException(CommonErrorCode.NOT_FOUND.getCode(), UserErrorMessage.USER_NOT_FOUND.getErrorMessage());
        }

        return BeanUtil.copyProperties(user, UserInfoVo.class);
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
