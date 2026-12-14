package com.scholarreviewagent.common.result;

import lombok.Data;

import java.io.Serializable;

/**
 * 全局统一响应结果。
 *
 * <p>所有 Controller 返回的业务数据都通过该对象包装，保证成功与失败响应结构一致。</p>
 *
 * @param <T> 响应数据类型
 */
@Data
public class Result<T> implements Serializable {

    // 序列化版本号，用于跨 JVM 传输时保持对象版本兼容。
    private static final long serialVersionUID = 1L;

    // 成功响应码。
    public static final String SUCCESS_CODE = "0";

    // 成功响应默认提示信息。
    public static final String SUCCESS_MESSAGE = "ok";

    /** 业务响应码，字符串类型，"0" 表示成功，非 "0" 表示失败。 */
    private String code;

    /** 响应提示信息。 */
    private String message;

    /** 响应业务数据，失败时通常为 null。 */
    private T data;

    /**
     * 构建成功响应。
     *
     * @param data 响应业务数据
     * @param <T>  响应数据类型
     * @return 成功响应对象
     */
    public static <T> Result<T> ok(T data) {
        Result<T> result = new Result<>();
        result.setCode(SUCCESS_CODE);
        result.setMessage(SUCCESS_MESSAGE);
        result.setData(data);
        return result;
    }

    /**
     * 构建无业务数据的成功响应。
     *
     * @param <T> 响应数据类型
     * @return 成功响应对象
     */
    public static <T> Result<T> ok() {
        return ok(null);
    }

    /**
     * 构建失败响应。
     *
     * @param code    字符串业务错误码
     * @param message 错误提示信息
     * @param <T>     响应数据类型
     * @return 失败响应对象
     */
    public static <T> Result<T> fail(String code, String message) {
        Result<T> result = new Result<>();
        result.setCode(code);
        result.setMessage(message);
        result.setData(null);
        return result;
    }
}
