package com.javaadmin.system.dto;

import lombok.Data;

import java.util.List;

/**
 * 用户-角色分配入参（M2 由用户管理页勾选角色触发）。
 * ⚠️ userId 不从请求体取（由路径参数 /{id} 注入，Controller 里 setUserId）：
 * @Valid 校验发生在方法体执行前，DTO 里若标 @NotNull(userId) 会在注入前就报 400 —— 勿再添加。
 */
@Data
public class RoleAssignDTO {

    private Long userId;

    private List<Long> roleIds;
}