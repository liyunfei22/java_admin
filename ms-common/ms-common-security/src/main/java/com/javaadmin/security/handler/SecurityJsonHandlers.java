package com.javaadmin.security.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.javaadmin.core.result.R;
import com.javaadmin.core.result.ResultCode;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * 未认证(401)/无权限(403) 统一 JSON 输出。
 * <p>学什么：Spring Security 的 401 走 AuthenticationEntryPoint、403 走 AccessDeniedHandler，
 * 两者默认返回 HTML 错误页——企业接口必须统一 JSON 结构，否则前端拦截器无法统一处理。
 * 这里组合成一个助手类供服务装配。
 */
public final class SecurityJsonHandlers {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private SecurityJsonHandlers() {
    }

    /** 未登录 / token 失效 → 401 */
    public static AuthenticationEntryPoint unauthorized() {
        return (request, response, authException) ->
                write(response, HttpServletResponse.SC_UNAUTHORIZED, R.failed(ResultCode.UNAUTHORIZED));
    }

    /** 已登录但无权限 → 403 */
    public static AccessDeniedHandler forbidden() {
        return (request, response, accessDeniedException) ->
                write(response, HttpServletResponse.SC_FORBIDDEN, R.failed(ResultCode.FORBIDDEN));
    }

    private static void write(HttpServletResponse response, int status, Object body) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(OBJECT_MAPPER.writeValueAsString(body));
    }

    /** 未使用的类型引用：用于 var 推断场景的中转站（可选） */
    public static void absorb(AuthenticationException e) {
    }
}