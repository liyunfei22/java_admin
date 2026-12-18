package com.javaadmin.web.exception;

import com.javaadmin.core.exception.BusinessException;
import com.javaadmin.core.result.R;
import com.javaadmin.core.result.ResultCode;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

/**
 * 全局异常处理器：所有 Controller 抛出的异常在这里统一变成 JSON，Controller 里不再有 try-catch。
 * <pre>
 * BusinessException（业务异常）  → 200 之外的业务码 + 友好消息（预期内失败，WARN 级日志）
 * 参数校验异常（@Valid/Bind）    → 400 + 第一条校验错误消息
 * 其他 RuntimeException          → 500 + 通用消息（预期外 bug，ERROR 级全栈日志，**不把堆栈漏给前端**）
 * </pre>
 * 学什么：单点异常收敛——约定「Service 抛业务异常、Advice 统一翻译」，日志分级（业务警告 vs 系统错误）
 * 让告警系统能一键区分"用户误操作"和"系统故障"。
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public R<Void> handleBusinessException(BusinessException e) {
        log.warn("[业务异常] code={}, msg={}", e.getCode(), e.getMessage());
        return R.failed(e.getCode(), e.getMessage());
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
    public R<Void> handleValidException(Exception e) {
        String message;
        if (e instanceof MethodArgumentNotValidException ex) {
            message = ex.getBindingResult().getFieldErrors().stream()
                    .findFirst()
                    .map(error -> error.getField() + " " + error.getDefaultMessage())
                    .orElse("参数校验失败");
        } else {
            message = ((BindException) e).getBindingResult().getFieldErrors().stream()
                    .findFirst()
                    .map(error -> error.getField() + " " + error.getDefaultMessage())
                    .orElse("参数校验失败");
        }
        return R.failed(ResultCode.BAD_REQUEST, message);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public R<Void> handleConstraintViolation(ConstraintViolationException e) {
        String message = e.getConstraintViolations().stream()
                .findFirst()
                .map(v -> v.getPropertyPath() + " " + v.getMessage())
                .orElse("参数校验失败");
        return R.failed(ResultCode.BAD_REQUEST, message);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public R<Void> handleMethodValidation(HandlerMethodValidationException e) {
        String message = e.getAllErrors().stream()
                .findFirst()
                .map(error -> error.getDefaultMessage())
                .orElse("参数校验失败");
        return R.failed(ResultCode.BAD_REQUEST, message);
    }

    /**
     * 方法级授权（@PreAuthorize）抛出的 AccessDeniedException 发生在 DispatcherServlet 拦截链内，
     * 会被本 Advice 捕获而不会走到 Spring Security 的 AccessDeniedHandler —— 必须显式转 403。
     * ⚠️ 经典坑：不加此处理器时无权限返回 500「系统繁忙」（被下方 Exception 兜底）而非 403。
     */
    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    @org.springframework.web.bind.annotation.ResponseStatus(org.springframework.http.HttpStatus.FORBIDDEN)
    public R<Void> handleAccessDenied(org.springframework.security.access.AccessDeniedException e) {
        log.warn("[无权限访问] {}", e.getMessage());
        return R.failed(ResultCode.FORBIDDEN);
    }

    @ExceptionHandler(Exception.class)
    public R<Void> handleException(Exception e) {
        log.error("[系统异常]", e);
        return R.failed(ResultCode.FAIL);
    }
}