package com.scholarreviewagent.dataservice.dto.user;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 用户账户凭据更新请求 DTO
 *
 * <p>承载当前用户修改账户名和新密码时提交的数据，不接收确认密码</p>
 */
@Data
public class UserAccountCredentialUpdateDto {

    // 序列化版本号
    private static final long serialVersionUID = 1L;

    /** 当前登录密码 */
    @NotBlank(message = "当前密码不能为空")
    @Schema(description = "当前登录密码", example = "old-password")
    private String currentPassword;

    /** 新登录账户名 */
    @Size(min = 3, max = 64, message = "账户名长度必须在3到64之间")
    @Pattern(
            regexp = "^[A-Za-z0-9_.-]+$",
            message = "账户名只允许字母、数字、下划线、点、连字符"
    )
    @Schema(description = "新登录账户名", example = "new_researcher")
    private String newUsername;

    /** 新登录密码 */
    @Size(min = 8, max = 64, message = "新密码长度必须在8到64之间")
    @Pattern(
            regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$",
            message = "新密码必须包含字母和数字"
    )
    @Schema(description = "新登录密码", example = "new-password-123")
    private String newPassword;
}
