package com.scholarreviewagent.dataservice.dto.user;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 用户资料更新请求 DTO
 *
 * <p>承载当前用户允许修改的基础字段，不包含用户名、角色和状态</p>
 */
@Data
public class UserProfileUpdateDto {

    // 序列化版本号
    private static final long serialVersionUID = 1L;

    /** 用户显示名称 */
    @Size(max = 128, message = "显示名称长度不能超过128")
    @Schema(description = "用户显示名称", example = "高级研究员")
    private String displayName;

    /** 用户邮箱 */
    @Size(max = 128, message = "邮箱长度不能超过128")
    @Email(message = "邮箱格式不正确")
    @Schema(description = "用户邮箱", example = "senior@example.com")
    private String email;
}
