package com.scholarreviewagent.dataservice.dto.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 用户注册请求 DTO
 *
 * <p>承载新用户注册时提交的账户名、密码和可选基础资料</p>
 */
@Data
public class RegisterRequestDto {

    // 序列化版本号
    private static final long serialVersionUID = 1L;

    /** 登录账户名 */
    @NotBlank(message = "账户名不能为空")
    @Size(min = 3, max = 64, message = "账户名长度必须在3到64之间")
    @Pattern(
            regexp = "^[A-Za-z0-9_.-]+$",
            message = "账户名只允许字母、数字、下划线、点、连字符"
    )
    @Schema(description = "登录账户名", example = "new_user")
    private String username;

    /** 登录密码 */
    @NotBlank(message = "密码不能为空")
    @Size(min = 8, max = 64, message = "密码长度必须在8到64之间")
    @Pattern(
            regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$",
            message = "密码必须包含字母和数字"
    )
    @Schema(description = "登录密码", example = "password-123")
    private String password;

    /** 用户显示名称 */
    @Size(max = 128, message = "显示名称长度不能超过128")
    @Schema(description = "用户显示名称", example = "New User")
    private String displayName;

    /** 用户邮箱 */
    @Email(message = "邮箱格式不正确")
    @Size(max = 128, message = "邮箱长度不能超过128")
    @Schema(description = "用户邮箱", example = "new_user@example.com")
    private String email;
}
