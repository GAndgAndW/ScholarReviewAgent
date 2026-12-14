package com.scholarreviewagent.dataservice.security;

/**
 * 认证业务错误码枚举。
 *
 * <p>与 API.md 中认证接口错误码保持一致。</p>
 */
public enum AuthErrorCode {

    // 用户名或密码错误。
    INVALID_USERNAME_OR_PASSWORD("40101"),

    // 账号已被禁用。
    ACCOUNT_DISABLED("40301");

    /** 错误码字符串。 */
    private final String code;

    /**
     * 创建认证错误码枚举值。
     *
     * @param code 错误码字符串
     */
    AuthErrorCode(String code) {
        this.code = code;
    }

    /**
     * 获取错误码字符串。
     *
     * @return 错误码字符串
     */
    public String getCode() {
        return code;
    }
}
