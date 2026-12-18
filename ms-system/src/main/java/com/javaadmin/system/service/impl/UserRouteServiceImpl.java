package com.javaadmin.system.service.impl;

import com.javaadmin.redis.constant.RedisKeys;
import com.javaadmin.redis.service.RedisService;
import com.javaadmin.system.converter.SysMenuConverter;
import com.javaadmin.system.entity.SysMenu;
import com.javaadmin.system.mapper.SysMenuMapper;
import com.javaadmin.system.service.PermissionService;
import com.javaadmin.system.service.UserRouteService;
import com.javaadmin.system.vo.SysMenuVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

/**
 * 动态菜单实现：
 * <pre>
 * - admin：全量菜单（免三层关联查询）
 * - 普通用户：user→role→menu 三层 JOIN 过滤（仅目录/菜单，不含按钮；hidden 不返回）
 * - 缓存 auth:menus:{userId}（12h），角色/菜单变更时 invalidate
 * - 树构建一次遍历（O(n)），避免 N+1
 * </pre>
 */
@Service
@RequiredArgsConstructor
public class UserRouteServiceImpl implements UserRouteService {

    private static final long CACHE_TTL_HOURS = 12;

    private final SysMenuMapper menuMapper;
    private final SysMenuConverter menuConverter;
    private final PermissionService permissionService;
    private final RedisService redisService;

    @Override
    public List<SysMenuVO> getUserMenus(Long userId) {
        // 缓存的是扁平 VO 列表的 JSON（含 children 嵌套），取回后重建树；
        // 泛型反序列化必须用 TypeReference（hutool 无法实例化 List 接口）
        var typeRef = new cn.hutool.core.lang.TypeReference<List<SysMenuVO>>() {
        };
        var cached = redisService.getJson(RedisKeys.AUTH_MENUS_PREFIX + userId, typeRef);
        if (cached.isPresent()) {
            return buildTree(cached.get());
        }
        List<SysMenu> menus = permissionService.isAdmin(userId)
                ? menuMapper.selectAdminVisibleMenus()
                : menuMapper.selectVisibleMenusByUserId(userId);
        redisService.setJson(RedisKeys.AUTH_MENUS_PREFIX + userId,
                menuConverter.toVOList(menus), CACHE_TTL_HOURS, TimeUnit.HOURS);
        return buildTree(menuConverter.toVOList(menus));
    }

    /** 一次遍历构建树：id → 节点索引，parent 存在的挂 children，否则为根 */
    private List<SysMenuVO> buildTree(List<SysMenuVO> vos) {
        Map<Long, SysMenuVO> index = vos.stream()
                .collect(java.util.stream.Collectors.toMap(SysMenuVO::getId, Function.identity()));
        java.util.LinkedHashSet<SysMenuVO> roots = new java.util.LinkedHashSet<>();
        for (SysMenuVO vo : vos) {
            SysMenuVO parent = index.get(vo.getParentId());
            if (parent != null) {
                parent.getChildren().add(vo);
            } else {
                roots.add(vo);
            }
        }
        return new java.util.ArrayList<>(roots);
    }
}