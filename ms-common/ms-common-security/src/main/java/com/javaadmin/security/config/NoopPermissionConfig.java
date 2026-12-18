package com.javaadmin.security.config;

import com.javaadmin.security.service.PermissionAuthorityService;
import com.javaadmin.security.service.impl.NoopPermissionServiceImpl;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 权限服务缺省装配：无真实实现（业务服务）时提供空权限实现。
 * ⚠️ 必须用 @Bean 方法级条件——类级 @ConditionalOnMissingBean 存在「自我匹配」陷阱
 * （评估时自己的定义已注册，条件恒不成立），2026-10-14 实测踩坑。
 * ms-system 的 PermissionServiceImpl 先注册 → 条件跳过。
 */
@Configuration
public class NoopPermissionConfig {

    @Bean
    @ConditionalOnMissingBean(PermissionAuthorityService.class)
    public PermissionAuthorityService noopPermissionService() {
        return new NoopPermissionServiceImpl();
    }
}