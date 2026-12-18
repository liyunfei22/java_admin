package com.javaadmin.system.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI 文档信息。访问：http://localhost:8082/swagger-ui.html （原生 springdoc UI）
 * /v3/api-docs 为规范 JSON。springdoc 自动扫描 @RestController + @Tag/@Operation 生成文档。
 * ⚠️ 曾用 Knife4j(doc.html) 于 2026-10-14 弃用：4.5.0 与 springdoc 2.9.x 不兼容。
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI().info(new Info()
                .title("java-admin 系统服务 API")
                .description("RBAC 用户/角色/菜单管理 + 认证（M2）")
                .version("1.0.0"));
    }
}