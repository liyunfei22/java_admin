package com.javaadmin.security.service.impl;

import com.javaadmin.security.service.PermissionAuthorityService;

import java.util.Set;

/**
 * 权限加载缺省实现（纯类）：业务服务（order/product/points 等，暂无细粒度权限点）
 * 未提供实现时由 NoopPermissionConfig 装配——SecurityContext 仅承载身份，
 * hasAuthority 恒为 false（未配置权限点的接口默认 authenticated 即可访问）。
 */
public class NoopPermissionServiceImpl implements PermissionAuthorityService {

    @Override
    public Set<String> getAuthorities(Long userId) {
        return Set.of();
    }
}