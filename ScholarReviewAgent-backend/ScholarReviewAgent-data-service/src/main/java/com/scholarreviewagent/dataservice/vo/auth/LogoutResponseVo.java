package com.scholarreviewagent.dataservice.vo.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 登出响应 VO
 *
 * <p>用于表达当前 Token 是否已成功登出</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LogoutResponseVo {

    // 序列化版本号
    private static final long serialVersionUID = 1L;

    /** 是否登出成功 */
    @Schema(description = "是否登出成功", example = "true")
    private boolean loggedOut;
}
