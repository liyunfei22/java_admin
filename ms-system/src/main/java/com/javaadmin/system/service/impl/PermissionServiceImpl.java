package com.javaadmin.system.service.impl;

import com.javaadmin.core.constant.CommonConstants;
import com.javaadmin.redis.constant.RedisKeys;
import com.javaadmin.redis.service.RedisService;
import com.javaadmin.security.service.PermissionAuthorityService;
import com.javaadmin.system.mapper.SysUserMapper;
import com.javaadmin.system.service.PermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * 权限加载实现（JWT 过滤器每请求懒加载的落点）：
 * <pre>
 * 1) admin 直通：角色含 admin → 全量权限（不改绑定、不查三层表）；
 * 2) 缓存三问（面试高频）：
 *    - 缓存什么：权限码集合（比角色码更细粒度，前端按钮权限同一份数据）；
 *    - 何时失效：角色/菜单变更时 DEL（M2 已挂接：分配角色、改菜单都清缓存）；
 *    - 读多写少：12h TTL 兜底，miss 则 DB 懒加载回填。
 * 3) Redis 用 JSON 字符串存 Set（RedisService 先行约定），读一次 GET 完成授权。
 * </pre>
 */
@Service
@RequiredArgsConstructor
public class PermissionServiceImpl implements PermissionService, PermissionAuthorityService {

    private static final long CACHE_TTL_HOURS = 12;

    private final SysUserMapper userMapper;
    private final RedisService redisService;

    @Override
    public Set<String> getAuthorities(Long userId) {
        // 缓存 miss 才查 DB（懒加载）；admin 用户权限在 DB 层级直接直通全量
        // ⚠️ 坑（已踩）：JSONUtil.toBean(jsonArray, HashSet.class) 不支持数组→集合，
        //    「must begin with '{'」→ 必须用 TypeReference 泛型反序列化
        var typeRef = new cn.hutool.core.lang.TypeReference<HashSet<String>>() {
        };
        var cached = redisService.getJson(RedisKeys.AUTH_PERMS_PREFIX + userId, typeRef);
        if (cached.isPresent()) {
            return cached.get();
        }
        Set<String> perms = getPerms(userId);
        redisService.setJson(RedisKeys.AUTH_PERMS_PREFIX + userId, perms, CACHE_TTL_HOURS, TimeUnit.HOURS);
        return perms;
    }

    @Override
    public Set<String> getPerms(Long userId) {
        if (isAdmin(userId)) {
            return new HashSet<>(userMapper.selectAllPerms());
        }
        return new HashSet<>(userMapper.selectPermsByUserId(userId));
    }

    @Override
    public Set<String> getRoleKeys(Long userId) {
        Set<String> roleKeys = new HashSet<>(userMapper.selectRoleKeysByUserId(userId));
        return CollectionUtils.isEmpty(roleKeys) ? Collections.emptySet() : roleKeys;
    }

    @Override
    public boolean isAdmin(Long userId) {
        return getRoleKeys(userId).contains(CommonConstants.ROLE_ADMIN);
    }

    /** 权限/菜单缓存失效（角色绑定、角色菜单、菜单权限变更时调用） */
    public void invalidate(Long userId) {
        redisService.delete(RedisKeys.AUTH_PERMS_PREFIX + userId);
        redisService.delete(RedisKeys.AUTH_MENUS_PREFIX + userId);
    }

    /** 全量失效（菜单权限点整体变化时：SCAN 按模式删，见 RedisService.scanAndDelete） */
    public void invalidateAll() {
        redisService.scanAndDelete(RedisKeys.AUTH_PERMS_PREFIX + "*");
        redisService.scanAndDelete(RedisKeys.AUTH_MENUS_PREFIX + "*");
    }
}