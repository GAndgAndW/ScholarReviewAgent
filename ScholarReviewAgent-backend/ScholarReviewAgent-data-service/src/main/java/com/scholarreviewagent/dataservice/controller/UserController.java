package com.scholarreviewagent.dataservice.controller;

import com.scholarreviewagent.common.result.Result;
import com.scholarreviewagent.dataservice.dto.user.UserProfileUpdateDto;
import com.scholarreviewagent.dataservice.service.UserService;
import com.scholarreviewagent.dataservice.vo.user.UserInfoVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户接口控制器
 *
 * <p>实现当前用户查询与资料更新接口，对应外部路径 /deep/research/users/**</p>
 */
@Tag(name = "用户管理", description = "当前用户资料查询与更新")
@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    /** 用户服务 */
    private final UserService userService;

    /**
     * 获取当前登录用户
     *
     * @param userIdHeader 网关注入的用户 ID Header
     * @return 当前用户基础信息包装结果
     */
    @Operation(summary = "获取当前用户", description = "返回当前登录用户的基础信息")
    @GetMapping("/me")
    public Result<UserInfoVo> getCurrentUser(
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader) {
        return Result.ok(userService.getCurrentUser(userIdHeader));
    }

    /**
     * 更新当前用户资料
     *
     * @param userIdHeader 网关注入的用户 ID Header
     * @param requestDto   用户资料更新请求 DTO
     * @return 更新后的用户基础信息包装结果
     */
    @Operation(summary = "更新用户资料", description = "更新当前用户的显示名称和邮箱")
    @PutMapping("/me/profile")
    public Result<UserInfoVo> updateProfile(
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader,
            @RequestBody @Valid UserProfileUpdateDto requestDto) {
        return Result.ok(userService.updateProfile(userIdHeader, requestDto));
    }
}
