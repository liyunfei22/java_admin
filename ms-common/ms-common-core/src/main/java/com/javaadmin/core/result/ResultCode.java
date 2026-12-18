package com.javaadmin.core.result;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 统一响应码。
 * <p>约定：2xx 成功；4xx 客户端错误；5xx 服务端错误；10xx+ 为业务错误码（各服务可自行扩展，区间互不重叠）。
 * <p>学什么：企业接口规范的核心——「响应码 + 消息 + 数据」三段式约定一旦统一，前后端联调、接口文档、监控告警全部对齐。
 */
@Getter
@RequiredArgsConstructor
public enum ResultCode {

    SUCCESS(200, "操作成功"),
    BAD_REQUEST(400, "请求参数有误"),
    UNAUTHORIZED(401, "未登录或登录已过期"),
    FORBIDDEN(403, "没有操作权限"),
    NOT_FOUND(404, "资源不存在"),
    FAIL(500, "系统繁忙，请稍后重试"),

    /* ---------- 业务错误码（10xx） ---------- */
    BUSINESS_ERROR(1000, "业务处理失败"),
    USERNAME_EXISTS(1001, "用户名已存在"),
    USER_DISABLED(1002, "用户已被禁用"),
    PASSWORD_ERROR(1003, "用户名或密码错误"),
    ROLE_KEY_EXISTS(1004, "角色标识已存在");

    private final int code;
    private final String msg;
}