package com.scholarreviewagent.common.constant.ErrorMessage;

import lombok.Getter;

/**
 * 用户认证错误信息
 *
 * <p>统一维护认证相关业务提示信息，错误码由错误码枚举单独维护</p>
 */
@Getter
public enum AuthErrorMessage {

    // 用户名或密码错误
    INVALID_USERNAME_OR_PASSWORD("用户名或密码错误"),

    // 账号已被禁用
    ACCOUNT_DISABLED("账号已被禁用"),

    // token 过期
    TOKEN_EXPIRE_ERROR("登录已过期，请重新登录"),

    // token 非法
    TOKEN_INLEGAL_ERROR("无效凭证，请重新登录");

    /** 错误信息 */
    private final String errorMessage;

    /**
     * 创建认证错误信息枚举值
     *
     * @param errorMessage 错误信息
     */
    AuthErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }
}
