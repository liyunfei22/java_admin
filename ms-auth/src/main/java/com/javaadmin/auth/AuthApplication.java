package com.javaadmin.auth;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * 认证服务入口（M3 拆分）：
 * - 验证码 / 登录 / 登出 / refresh 旋转 / 踢人 / JWT 签发
 * - 零库服务：用户数据经 Feign 调 ms-system /rpc/user；全部状态放 Redis
 * - Feign 契约在 ms-api，跨服务调用经 Nacos 服务发现
 */
@SpringBootApplication(scanBasePackages = "com.javaadmin")
@EnableFeignClients(basePackages = "com.javaadmin.api.feign")
public class AuthApplication {

    public static void main(String[] args) {
        SpringApplication.run(AuthApplication.class, args);
    }
}