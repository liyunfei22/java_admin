package com.javaadmin.api.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.Set;

/**
 * 内部用户认证信息（跨服务契约）：auth 服务经 Feign 从 system 获取登录鉴权所需的最小集。
 * 含密码哈希（仅限受信内部通道）+ 角色 + 权限。
 */
@Data
public class UserAuthDTO implements Serializable {

    private Long id;
    private String username;
    private String password;

    /** 0 正常 / 1 禁用 */
    private Integer status;

    /** 角色标识集合（前端展示 + admin 判定） */
    private Set<String> roles;

    /** 权限码集合 */
    private Set<String> perms;
}