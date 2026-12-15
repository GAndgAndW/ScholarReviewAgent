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
    USER_NOT_FOUND("用户不存在");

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
