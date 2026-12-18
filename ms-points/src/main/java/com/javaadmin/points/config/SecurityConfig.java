package com.javaadmin.points.config;

import com.javaadmin.security.filter.HeaderAuthenticationFilter;
import com.javaadmin.security.handler.SecurityJsonHandlers;
import com.javaadmin.security.service.PermissionAuthorityService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * points 安全链（M3 通用模板）。业务入口主要是 MQ 消费（走 @Transactional + 数据库），
 * HTTP 侧预留接口展示积分与流水。
 */
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final PermissionAuthorityService permissionAuthorityService;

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
                                "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/v3/api-docs",
                                "/favicon.ico", "/error"
                        ).permitAll()
                        .anyRequest().authenticated())
                .addFilterBefore(headerFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}