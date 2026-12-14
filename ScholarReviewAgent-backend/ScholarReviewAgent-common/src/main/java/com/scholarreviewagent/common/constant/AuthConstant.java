package com.scholarreviewagent.common.constant;

import lombok.Getter;

/**
 * 认证通用常量枚举
 *
 * <p>统一维护 Token 前缀、黑名单键前缀和用户上下文请求头名称</p>
 */
@Getter
public enum AuthConstant {

    // Bearer Token 前缀
    BEARER_PREFIX("Bearer "),

    // Token 黑名单 Redis 键前缀
    TOKEN_BLACKLIST_KEY_PREFIX("auth:token:blacklist:"),

    // 用户 ID 请求头
    HEADER_USER_ID("X-User-Id"),

    // 用户名请求头
    HEADER_USERNAME("X-User-Name"),

    // 用户角色请求头
    HEADER_ROLES("X-User-Roles"),

    // Token JTI 请求头
    HEADER_TOKEN_JTI("X-Token-Jti");

    /** 常量值
     * -- GETTER --
     *  获取常量值
     *
     * @return 常量值
     */
    private final String value;

    /**
     * 创建认证常量枚举值
     *
     * @param value 常量值
     */
    AuthConstant(String value) {
        this.value = value;
    }

}
