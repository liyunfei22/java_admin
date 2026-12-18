package com.javaadmin.auth.service;

import com.javaadmin.auth.dto.LoginDTO;
import com.javaadmin.auth.dto.RefreshDTO;
import com.javaadmin.auth.vo.LoginResultVO;

/**
 * 认证服务（M3 拆分后原样落位）：验证码/登录/登出/refresh。
 * 关键变化：用户数据与登录日志改走 Feign（ms-api 契约），本服务成为零库服务。
 */
public interface AuthService {

    com.javaadmin.auth.vo.CaptchaVO captcha();

    LoginResultVO login(LoginDTO dto, String ip);

    void logout(String jti);

    LoginResultVO refresh(RefreshDTO dto);
}