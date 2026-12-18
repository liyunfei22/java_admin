package com.javaadmin.system.controller;

import com.javaadmin.core.result.R;
import com.javaadmin.security.context.SecurityUtils;
import com.javaadmin.security.model.LoginUser;
import com.javaadmin.system.entity.SysUser;
import com.javaadmin.system.mapper.SysUserMapper;
import com.javaadmin.system.service.PermissionService;
import com.javaadmin.system.service.UserRouteService;
import com.javaadmin.system.vo.SysMenuVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 当前登录用户信息与动态路由（前端登录后一次性拉取）。
 */
@Tag(name = "用户信息", description = "登录用户 getInfo 与动态路由")
@RestController
@RequestMapping("/system/user/me")
@RequiredArgsConstructor
public class UserMeController {

    private final SysUserMapper userMapper;
    private final PermissionService permissionService;
    private final UserRouteService userRouteService;

    @Operation(summary = "当前用户信息 + 角色 + 权限码（前端按钮级权限依据）")
    @GetMapping
    public R<Map<String, Object>> me() {
        Long userId = SecurityUtils.requireUserId();
        SysUser user = userMapper.selectById(userId);
        Map<String, Object> result = new HashMap<>(4);
        Map<String, Object> userInfo = new HashMap<>(6);
        userInfo.put("id", user.getId());
        userInfo.put("username", user.getUsername());
        userInfo.put("nickname", user.getNickname());
        userInfo.put("email", user.getEmail());
        userInfo.put("avatar", "");           // M6 接 MinIO 上传
        result.put("user", userInfo);
        result.put("roles", permissionService.getRoleKeys(userId));
        result.put("perms", permissionService.getPerms(userId));
        return R.ok(result);
    }

    @Operation(summary = "动态路由（菜单树）+ 权限码（前端 router.addRoute 装配）")
    @GetMapping("/routes")
    public R<Map<String, Object>> routes() {
        LoginUser loginUser = SecurityUtils.getLoginUser();
        Long userId = loginUser.getId();
        List<SysMenuVO> menus = userRouteService.getUserMenus(userId);
        Map<String, Object> result = new HashMap<>(4);
        result.put("menus", menus);
        result.put("perms", permissionService.getPerms(userId));
        return R.ok(result);
    }
}