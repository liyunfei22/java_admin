package com.javaadmin.system.service;

import java.util.Set;

/**
 * 权限数据服务：RBAC 权限的唯一读入口（admin 角色直通全量权限）。
 * 被四个场景共用：JWT 过滤器授权（含缓存）、getInfo 用户信息、RPC 认证信息、前端按钮权限。
 */
public interface PermissionService {

    /** 用户角色标识集合 */
    Set<String> getRoleKeys(Long userId);

    /** 用户权限码集合（admin 直通全量） */
    Set<String> getPerms(Long userId);

    boolean isAdmin(Long userId);
}