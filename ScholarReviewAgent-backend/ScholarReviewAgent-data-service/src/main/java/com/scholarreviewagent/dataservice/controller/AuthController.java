package com.scholarreviewagent.dataservice.controller;

import com.scholarreviewagent.common.result.Result;
import com.scholarreviewagent.dataservice.dto.auth.LoginRequestDto;
import com.scholarreviewagent.dataservice.dto.auth.RegisterRequestDto;
import com.scholarreviewagent.dataservice.service.AuthService;
import com.scholarreviewagent.dataservice.vo.auth.LoginResponseVo;
import com.scholarreviewagent.dataservice.vo.auth.LogoutResponseVo;
import com.scholarreviewagent.dataservice.vo.user.UserInfoVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口控制器
 *
 * <p>实现用户注册、登录与登出接口，对应外部路径 /deep/research/auth/**</p>
 */
@Slf4j
@Tag(name = "认证管理", description = "用户注册、登录与登出")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    /** 认证服务 */
    private final AuthService authService;

    /**
     * 用户注册
     *
     * @param requestDto 注册请求 DTO
     * @return 用户基础信息包装结果
     */
    @Operation(summary = "用户注册", description = "创建用户账号，不签发 Token")
    @PostMapping("/register")
    public Result<UserInfoVo> register(@RequestBody @Valid RegisterRequestDto requestDto) {
        return Result.ok(authService.register(requestDto));
    }

    /**
     * 用户登录
     *
     * @param requestDto 登录请求 DTO
     * @param request    HTTP 请求对象，用于调试请求路径
     * @return 登录响应包装结果
     */
    @Operation(summary = "用户登录", description = "校验账号密码成功后签发 JWT")
    @PostMapping("/login")
    public Result<LoginResponseVo> login(@RequestBody @Valid LoginRequestDto requestDto,
                                         HttpServletRequest request) {
        log.debug("Login request path: method={}, uri={}, queryString={}",
                request.getMethod(),
                request.getRequestURI(),
                request.getQueryString());

        return Result.ok(authService.login(requestDto));
    }

    /**
     * 用户登出
     *
     * @param authorization Authorization 请求头
     * @return 登出响应包装结果
     */
    @Operation(summary = "用户登出", description = "将当前 Token 写入黑名单")
    @PostMapping("/logout")
    public Result<LogoutResponseVo> logout(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return Result.ok(authService.logout(authorization));
    }
}
