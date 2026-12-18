package com.javaadmin.system.config;

import com.javaadmin.security.filter.HeaderAuthenticationFilter;
import com.javaadmin.security.handler.SecurityJsonHandlers;
import com.javaadmin.security.service.PermissionAuthorityService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * M3 安全链：服务端不再自验 JWT（网关统一鉴权）——改信任网关注入的身份头重建 SecurityContext。
 * <pre>
 * 白名单：内部 rpc（服务间，Feign 直连无网关头）、OpenAPI 静态资源。
 * 401/403 逻辑：
 *   - 网关已挡掉未登录请求（无 X-User-Id 头 → 本服务内也没上下文 → 走 entryPoint 401，双保险）
 *   - 权限不足 → @PreAuthorize → AccessDeniedException → 403（GlobalExceptionHandler 处理）
 * </pre>
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final PermissionAuthorityService permissionAuthorityService;

    /** BCrypt：种子数据初始化（DataInitializer）与后续修改密码共用 */
    @Bean
    public org.springframework.security.crypto.password.PasswordEncoder passwordEncoder() {
        return new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        HeaderAuthenticationFilter headerFilter = new HeaderAuthenticationFilter(permissionAuthorityService);

        http.csrf(csrf -> csrf.disable())
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(SecurityJsonHandlers.unauthorized())
                        .accessDeniedHandler(SecurityJsonHandlers.forbidden()))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/rpc/**",
                                "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/v3/api-docs",
                                "/favicon.ico", "/error"
                        ).permitAll()
                        .anyRequest().authenticated())
                .addFilterBefore(headerFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}