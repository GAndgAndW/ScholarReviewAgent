package com.scholarreviewagent.dataservice.service;

import com.scholarreviewagent.dataservice.dto.user.UserAccountCredentialUpdateDto;
import com.scholarreviewagent.dataservice.dto.user.UserProfileUpdateDto;
import com.scholarreviewagent.dataservice.vo.user.UserInfoVo;

/**
 * 用户服务接口
 *
 * <p>定义当前用户查询、资料更新与账户凭据更新业务能力，具体实现由 UserServiceImpl 提供</p>
 */
public interface UserService {

    /**
     * 查询当前用户
     *
     * @param userIdHeader 网关注入的用户 ID Header
     * @return 用户基础信息 VO
     */
    UserInfoVo getCurrentUser(String userIdHeader);

    /**
     * 更新当前用户资料
     *
     * @param userIdHeader 网关注入的用户 ID Header
     * @param requestDto   用户资料更新请求 DTO
     * @return 更新后的用户基础信息 VO
     */
    UserInfoVo updateProfile(String userIdHeader, UserProfileUpdateDto requestDto);

    /**
     * 更新当前用户账户名与密码
     *
     * @param userIdHeader  网关注入的用户 ID Header
     * @param authorization Authorization 请求头
     * @param requestDto    账户凭据更新请求 DTO
     * @return 更新后的用户基础信息 VO
     */
    UserInfoVo updateAccountCredential(String userIdHeader,
                                       String authorization,
                                       UserAccountCredentialUpdateDto requestDto);
}
