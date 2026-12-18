package com.javaadmin.security.model;

import lombok.Getter;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.io.Serializable;
import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 登录用户模型：SecurityContext 中的 principal。
 * <p>设计要点：
 * 1) 只承载「认证元数据」（uid/username/权限码），不存密码——与 auth 服务解耦，M3 拆服务后 gateway
 *    只传 X-User-Id 头，服务端据此重建；
 * 2) authorities 是权限码集合（如 system:user:list），DRY：前端按钮权限、后端 @PreAuthorize、缓存全部
 *    用同一份数据；
 * 3) 实现 UserDetails 而非自定义 principal：让 hasAuthority() 等 Spring Security 表达式开箱即用，
 *    免去手动转换。
 */
@Getter
public class LoginUser implements UserDetails, Serializable {

    private final Long id;
    private final String username;
    private final Set<String> perms;

    public LoginUser(Long id, String username, Set<String> perms) {
        this.id = id;
        this.username = username;
        this.perms = perms;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return perms.stream().map(SimpleGrantedAuthority::new).collect(Collectors.toSet());
    }

    /* UserDetails 接口：本系统无密码校验需求（认证在 auth 服务完成），固定放行 */

    @Override
    public String getPassword() {
        return null;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }
}