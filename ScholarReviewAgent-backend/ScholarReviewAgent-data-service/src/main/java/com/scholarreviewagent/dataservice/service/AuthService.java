package com.scholarreviewagent.dataservice.service;

import com.scholarreviewagent.dataservice.dto.auth.LoginRequestDto;
import com.scholarreviewagent.dataservice.vo.auth.LoginResponseVo;

/**
 * 认证服务接口。
 *
 * <p>定义登录业务能力，具体实现由 AuthServiceImpl 提供。</p>
 */
public interface AuthService {

    /**
     * 用户登录。
     *
     * @param requestDto 登录请求 DTO
     * @return 登录响应 VO
     */
    LoginResponseVo login(LoginRequestDto requestDto);
}
