package com.scholarreviewagent.dataservice.security;

/**
 * 用户账号状态枚举。
 *
 * <p>与 user_account.status 字段取值保持一致。</p>
 */
public enum AccountStatus {

    // 启用状态。
    ACTIVE("ACTIVE"),

    // 禁用状态。
    DISABLED("DISABLED");

    /** 状态值。 */
    private final String value;

    /**
     * 创建账号状态枚举值。
     *
     * @param value 状态值
     */
    AccountStatus(String value) {
        this.value = value;
    }

    /**
     * 获取状态值。
     *
     * @return 状态值字符串
     */
    public String getValue() {
        return value;
    }
}
