package com.javaadmin.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 网关服务入口（M3）。
 * WebFlux 栈：路由 lb://ms-auth、lb://ms-system；认证职责集中在 GatewayAuthFilter
 * （JWT 验签 → Redis 会话校验 → 注入/剥离身份头）。
 */
@SpringBootApplication(scanBasePackages = "com.javaadmin")
public class GatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }
}