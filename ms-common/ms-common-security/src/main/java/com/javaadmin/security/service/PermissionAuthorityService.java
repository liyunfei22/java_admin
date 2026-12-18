package com.javaadmin.security.service;

import java.util.Set;

/**
 * 权限加载服务（服务方实现）：登录用户权限码集合；实现方负责缓存与失效。
 * <p>解耦意图：过滤器只依赖「按 userId 拿权限」的抽象——system 服务实现为
 * 「Redis 缓存 → miss 则查 RBAC 五表」，未来数据权限/团队权限变体也替换该实现即可。
 */
public interface PermissionAuthorityService {

    /** 用户权限码集合（如 [system:user:list, ...]；超管返回全量），永不为 null */
    Set<String> getAuthorities(Long userId);
}