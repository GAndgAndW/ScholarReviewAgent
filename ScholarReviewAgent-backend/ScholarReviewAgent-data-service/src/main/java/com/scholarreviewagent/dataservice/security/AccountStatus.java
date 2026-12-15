package com.scholarreviewagent.dataservice.security;

import lombok.Getter;

/**
 * 用户账号状态枚举
 *
 * <p>与 user_account.status 字段取值保持一致</p>
 */
@Getter
public enum AccountStatus {

    // 启用状态
    ACTIVE("ACTIVE"),

    // 禁用状态
    DISABLED("DISABLED");

    /** 状态值
     * -- GETTER --
     *  获取状态值
     *
     * @return 状态值字符串
     */
    private final String value;

    /**
     * 创建账号状态枚举值
     *
     * @param value 状态值
     */
    AccountStatus(String value) {
        this.value = value;
    }

}
