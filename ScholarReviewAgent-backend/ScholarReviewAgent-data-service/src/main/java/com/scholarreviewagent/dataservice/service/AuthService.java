package com.scholarreviewagent.dataservice.service;

import com.scholarreviewagent.dataservice.dto.auth.LoginRequestDto;
import com.scholarreviewagent.dataservice.dto.auth.RegisterRequestDto;
import com.scholarreviewagent.dataservice.vo.auth.LoginResponseVo;
import com.scholarreviewagent.dataservice.vo.auth.LogoutResponseVo;
import com.scholarreviewagent.dataservice.vo.user.UserInfoVo;

/**
 * 认证服务接口
 *
 * <p>定义用户注册、登录和登出业务能力，具体实现由 AuthServiceImpl 提供</p>
 */
public interface AuthService {

    /**
     * 用户注册
     *
     * @param requestDto 注册请求 DTO
     * @return 用户基础信息 VO
     */
    UserInfoVo register(RegisterRequestDto requestDto);

    /**
     * 用户登录
     *
     * @param requestDto 登录请求 DTO
     * @return 登录响应 VO
     */
    LoginResponseVo login(LoginRequestDto requestDto);

    /**
     * 用户登出
     *
     * @param authorization Authorization 请求头
     * @return 登出响应 VO
     */
    LogoutResponseVo logout(String authorization);
}
