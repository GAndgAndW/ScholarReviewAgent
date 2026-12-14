package com.scholarreviewagent.dataservice.controller;

import com.scholarreviewagent.common.result.Result;
import com.scholarreviewagent.dataservice.dto.auth.LoginRequestDto;
import com.scholarreviewagent.dataservice.service.AuthService;
import com.scholarreviewagent.dataservice.vo.auth.LoginResponseVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口控制器。
 *
 * <p>当前仅实现用户登录接口，对应外部路径 /deep/research/auth/login。</p>
 */
@Slf4j
@Tag(name = "认证管理", description = "用户登录接口")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    /** 认证服务。 */
    private final AuthService authService;

    /**
     * 用户登录。
     *
     * @param requestDto 登录请求 DTO
     * @return 登录响应包装结果
     */
    @Operation(summary = "用户登录", description = "校验账号密码成功后签发 JWT")
    @PostMapping("/login")
    public Result<LoginResponseVo> login(@RequestBody @Valid LoginRequestDto requestDto) {
        return Result.ok(authService.login(requestDto));
    }
}
