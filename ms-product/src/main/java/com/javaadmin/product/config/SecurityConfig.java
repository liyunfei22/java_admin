package com.javaadmin.product.config;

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
 * product 安全链（M3 通用模板）：信任网关注入的身份头；/rpc/** 放行（服务间直连）。
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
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
                                "/rpc/**",
                                "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/v3/api-docs",
                                "/favicon.ico", "/error"
                        ).permitAll()
                        .anyRequest().authenticated())
                .addFilterBefore(headerFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}