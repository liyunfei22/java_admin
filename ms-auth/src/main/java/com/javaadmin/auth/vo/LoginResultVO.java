package com.javaadmin.auth.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 登录成功出参：双 token。access 走网关，refresh 仅用于 /auth/refresh（旋转式）。
 */
@Data
@Builder
public class LoginResultVO {

    private String accessToken;
    private String refreshToken;
    private long expiresIn;
    private String tokenType = "Bearer";
}