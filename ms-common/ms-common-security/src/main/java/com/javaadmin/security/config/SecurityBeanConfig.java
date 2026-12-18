package com.javaadmin.security.config;

import com.javaadmin.security.token.JwtProperties;
import com.javaadmin.security.token.JwtTokenProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * JWT 组件装配（common-security 的纯 Java 部分，Servlet/WebFlux 通用）：
 * 仅 auth 类服务装配（javaadmin.jwt.enabled=false 的服务如 ms-system 不创建，避免无谓密钥依赖）。
 * PasswordEncoder 由各服务自装配（避免 common 无谓依赖 spring-security-crypto）。
 */
@Configuration
@EnableConfigurationProperties(JwtProperties.class)
public class SecurityBeanConfig {

    @Bean
    @ConditionalOnProperty(prefix = "javaadmin.jwt", name = "enabled", havingValue = "true", matchIfMissing = true)
    public JwtTokenProvider jwtTokenProvider(JwtProperties properties) throws Exception {
        var keyPair = com.javaadmin.security.util.JwtKeyStore.loadOrGenerate(properties);
        return new JwtTokenProvider(keyPair.getPrivate(), keyPair.getPublic(),
                properties.getAccessExpire(), properties.getRefreshExpire());
    }
}