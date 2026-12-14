package com.scholarreviewagent.dataservice.vo.user;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 用户基础信息 VO。
 *
 * <p>用于登录响应和当前用户查询接口，禁止包含密码哈希等敏感字段。</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserInfoVo {

    // 序列化版本号，用于跨 JVM 传输时保持对象版本兼容。
    private static final long serialVersionUID = 1L;

    /** 用户唯一 ID。 */
    @Schema(description = "用户 ID", example = "1001")
    private Long id;

    /** 用户登录名。 */
    @Schema(description = "登录名", example = "researcher")
    private String username;

    /** 用户显示名称。 */
    @Schema(description = "显示名称", example = "研究员")
    private String displayName;

    /** 用户邮箱。 */
    @Schema(description = "邮箱", example = "researcher@example.com")
    private String email;

    /** 用户角色。 */
    @Schema(description = "用户角色", example = "USER")
    private String role;

    /** 用户状态。 */
    @Schema(description = "用户状态", example = "ACTIVE")
    private String status;
}
