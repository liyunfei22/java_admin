package com.javaadmin.core.exception;

import com.javaadmin.core.result.ResultCode;
import lombok.Getter;

/**
 * 业务异常：Service 层校验失败时主动抛出，由 ms-common-web 的全局异常处理器统一转成 JSON。
 * <p>与系统异常（空指针/IO 等）的区别：业务异常是「预期内的失败」，用 ResultCode 表达；
 * 系统异常是「预期外的 bug」，走 500 + 日志全栈。
 * <p>学什么：异常分层——业务异常 vs 系统异常分开处理，是接口稳定性的基石。
 */
@Getter
public class BusinessException extends RuntimeException {

    private final int code;

    public BusinessException(ResultCode resultCode) {
        super(resultCode.getMsg());
        this.code = resultCode.getCode();
    }

    public BusinessException(ResultCode resultCode, String message) {
        super(message);
        this.code = resultCode.getCode();
    }

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }
}