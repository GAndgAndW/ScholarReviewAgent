package com.scholarreviewagent.common.exception;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 业务异常。
 *
 * <p>用于表达可预期的业务失败，例如参数不合法、资源不存在、任务状态冲突等。</p>
 * <p>该异常通常会被全局异常处理器捕获，并转换为 {@code Result.fail} 响应。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class BizException extends RuntimeException {

    // 序列化版本号，用于异常对象跨 JVM 传输时保持版本兼容。
    private static final long serialVersionUID = 1L;

    /** 字符串业务错误码，用于前端按错误码进行差异化处理。 */
    private final String code;

    /**
     * 创建业务异常。
     *
     * @param code    字符串业务错误码
     * @param message 异常提示信息
     */
    public BizException(String code, String message) {
        super(message);
        this.code = code;
    }
}
