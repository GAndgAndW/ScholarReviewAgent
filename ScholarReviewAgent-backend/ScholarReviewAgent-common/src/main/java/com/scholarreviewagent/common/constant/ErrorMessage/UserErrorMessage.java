package com.scholarreviewagent.common.constant.ErrorMessage;

import lombok.Getter;

/**
 * 用户业务错误信息
 *
 * <p>统一维护用户相关业务提示信息，错误码由错误码枚举单独维护</p>
 */
@Getter
public enum UserErrorMessage {

    // 用户身份上下文无效
    USER_CONTEXT_INVALID("用户身份上下文无效"),

    // 用户不存在
    USER_NOT_FOUND("用户不存在"),

    // 当前密码错误
    CURRENT_PASSWORD_INCORRECT("当前密码错误"),

    // 新账户名已被占用
    NEW_USERNAME_EXISTS("新账户名已被占用"),

    // 新密码与原密码相同
    NEW_PASSWORD_SAME_AS_OLD("新密码不得与原密码相同"),

    // 未提交任何凭据修改
    NO_CREDENTIAL_TO_UPDATE("至少需要修改账户名或新密码"),

    // 账户名已存在
    USERNAME_ALREADY_EXISTS("账户名已存在");

    /** 错误信息 */
    private final String errorMessage;

    /**
     * 创建用户错误信息枚举值
     *
     * @param errorMessage 错误信息
     */
    UserErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }
}
