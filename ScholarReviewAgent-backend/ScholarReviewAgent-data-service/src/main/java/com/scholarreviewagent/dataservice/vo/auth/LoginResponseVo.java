package com.scholarreviewagent.dataservice.vo.auth;

import com.scholarreviewagent.dataservice.vo.user.UserInfoVo;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 登录响应 VO。
 *
 * <p>登录成功后返回 JWT、Token 类型、有效期和用户基础信息。</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginResponseVo implements Serializable {

    // Bearer Token 类型常量。
    public static final String TOKEN_TYPE_BEARER = "Bearer";

    // 序列化版本号，用于跨 JVM 传输时保持对象版本兼容。
    private static final long serialVersionUID = 1L;

    /** JWT 访问令牌。 */
    @Schema(description = "JWT 访问令牌")
    private String accessToken;

    /** Token 类型，固定为 Bearer。 */
    @Schema(description = "Token 类型", example = "Bearer")
    private String tokenType;

    /** Token 有效期，单位秒。 */
    @Schema(description = "Token 有效期，单位秒", example = "86400")
    private long expiresIn;

    /** 当前登录用户基础信息。 */
    @Schema(description = "当前登录用户基础信息")
    private UserInfoVo userInfo;
}
