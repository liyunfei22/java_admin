package com.javaadmin.system.service;

import com.javaadmin.system.dto.RoleAssignDTO;

/**
 * 用户-角色分配（RBAC 的核心接线：授权数据一变，权限缓存立即失效）。
 */
public interface RoleAssignService {

    /** 全量覆盖式分配：删旧插新 + 失效权限/菜单缓存（最迟下一请求生效） */
    void assignRoles(RoleAssignDTO dto);

    /** 用户已绑定的角色 id 列表（编辑回显） */
    java.util.List<Long> getUserRoleIds(Long userId);
}