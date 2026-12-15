package com.scholarreviewagent.dataservice.service;

import com.scholarreviewagent.dataservice.vo.user.UserInfoVo;

/**
 * 用户服务接口
 *
 * <p>定义当前用户查询业务能力，具体实现由 UserServiceImpl 提供</p>
 */
public interface UserService {

    /**
     * 查询当前用户
     *
     * @param userIdHeader 网关注入的用户 ID Header
     * @return 用户基础信息 VO
     */
    UserInfoVo getCurrentUser(String userIdHeader);
}
