package com.scholarreviewagent.dataservice.exception;

import com.scholarreviewagent.common.exception.BizException;
import com.scholarreviewagent.common.exception.CommonErrorCode;
import com.scholarreviewagent.common.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 数据服务全局异常处理器。
 *
 * <p>将业务异常、参数校验异常和未知异常统一转换为 Result 响应。</p>
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 处理业务异常。
     *
     * @param exception 业务异常
     * @return 失败响应
     */
    @ExceptionHandler(BizException.class)
    public Result<Void> handleBizException(BizException exception) {
        return Result.fail(exception.getCode(), exception.getMessage());
    }

    /**
     * 处理参数校验异常。
     *
     * @param exception 参数校验异常
     * @return 失败响应
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleValidationException(MethodArgumentNotValidException exception) {
        FieldError fieldError = exception.getBindingResult().getFieldError();
        String message = fieldError == null ? "参数校验失败" : fieldError.getDefaultMessage();
        return Result.fail(CommonErrorCode.VALIDATION_FAILED.getCode(), message);
    }

    /**
     * 处理未知异常。
     *
     * @param exception 未知异常
     * @return 失败响应
     */
    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception exception) {
        log.error("data-service unexpected exception", exception);
        return Result.fail(CommonErrorCode.INTERNAL_ERROR.getCode(), "服务内部错误");
    }
}
