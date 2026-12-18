package com.javaadmin.auth.controller;

import com.javaadmin.auth.dto.LoginDTO;
import com.javaadmin.auth.dto.RefreshDTO;
import com.javaadmin.auth.service.AuthService;
import com.javaadmin.auth.vo.CaptchaVO;
import com.javaadmin.auth.vo.LoginResultVO;
import com.javaadmin.core.result.R;
import com.javaadmin.security.filter.HeaderAuthenticationFilter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口（M3 正式落位 auth 服务，path 不变——网关白名单按路径放行）。
 * logout 的身份来自网关注入的 X-Jti 头（网关已验签过 token）。
 */
@Tag(name = "认证", description = "验证码 / 登录 / 登出 / 刷新 token")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "获取验证码（uuid 随表单回传）")
    @GetMapping("/captcha")
    public R<CaptchaVO> captcha() {
        return R.ok(authService.captcha());
    }

    @Operation(summary = "登录（验证码 + 用户名密码）")
    @PostMapping("/login")
    public R<LoginResultVO> login(@Valid @RequestBody LoginDTO dto, HttpServletRequest request) {
        return R.ok(authService.login(dto, clientIp(request)), "登录成功");
    }

    @Operation(summary = "退出登录（accessToken 立即失效）")
    @PostMapping("/logout")
    public R<Void> logout(HttpServletRequest request) {
        // 网关校验 token 后注入 X-Jti（HEADER_JTI 常量即契约）
        authService.logout(request.getHeader(HeaderAuthenticationFilter.HEADER_JTI));
        return R.ok();
    }

    @Operation(summary = "刷新 token（旋转式：旧 access/refresh 一并作废）")
    @PostMapping("/refresh")
    public R<LoginResultVO> refresh(@Valid @RequestBody RefreshDTO dto) {
        return R.ok(authService.refresh(dto), "刷新成功");
    }

    private String clientIp(HttpServletRequest request) {
        String ip = request.getRemoteAddr();
        return "0:0:0:0:0:0:0:1".equals(ip) ? "127.0.0.1" : ip;
    }
}