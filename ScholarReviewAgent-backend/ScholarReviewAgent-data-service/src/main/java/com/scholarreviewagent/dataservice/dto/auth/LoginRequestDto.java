package com.scholarreviewagent.dataservice.dto.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 登录请求 DTO。
 *
 * <p>承载用户登录时提交的账号和密码。</p>
 */
@Data
public class LoginRequestDto {

    // 序列化版本号，用于跨 JVM 传输时保持对象版本兼容。
    private static final long serialVersionUID = 1L;

    /** 用户登录名。 */
    @NotBlank(message = "用户名不能为空")
    @Schema(description = "用户登录名", example = "researcher")
    private String username;

    /** 用户密码明文，仅在传输阶段存在，服务端不得记录明文。 */
    @NotBlank(message = "密码不能为空")
    @Schema(description = "用户密码", example = "123456")
    private String password;
}
