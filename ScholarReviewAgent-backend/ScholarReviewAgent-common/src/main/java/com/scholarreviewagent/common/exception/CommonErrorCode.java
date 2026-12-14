package com.scholarreviewagent.common.exception;

/**
 * 全局通用错误码枚举。
 *
 * <p>所有服务共用该组错误码，业务服务可在此基础上定义自身专用错误码。</p>
 */
public enum CommonErrorCode {

    // 成功。
    SUCCESS("0"),

    // 参数校验失败。
    VALIDATION_FAILED("40001"),

    // 未登录或 Token 失效。
    UNAUTHORIZED("40101"),

    // 无权限访问资源。
    FORBIDDEN("40301"),

    // 资源不存在。
    NOT_FOUND("40401"),

    // 状态冲突。
    CONFLICT("40901"),

    // 外部接口限流。
    RATE_LIMITED("42901"),

    // 服务内部错误。
    INTERNAL_ERROR("50001"),

    // 模型调用失败。
    MODEL_ERROR("50002"),

    // 工具调用失败。
    TOOL_ERROR("50003"),

    // 用户凭据无效。
    CREDENTIAL_INVALID("50004"),

    // 导出失败。
    EXPORT_ERROR("50005");

    /** 错误码字符串。 */
    private final String code;

    /**
     * 创建错误码枚举值。
     *
     * @param code 错误码字符串
     */
    CommonErrorCode(String code) {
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
