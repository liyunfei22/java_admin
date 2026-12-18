package com.javaadmin.system.bootstrap;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.javaadmin.core.constant.CommonConstants;
import com.javaadmin.system.entity.SysMenu;
import com.javaadmin.system.entity.SysRole;
import com.javaadmin.system.entity.SysRoleMenu;
import com.javaadmin.system.entity.SysUser;
import com.javaadmin.system.entity.SysUserRole;
import com.javaadmin.system.mapper.SysMenuMapper;
import com.javaadmin.system.mapper.SysRoleMapper;
import com.javaadmin.system.mapper.SysRoleMenuMapper;
import com.javaadmin.system.mapper.SysUserMapper;
import com.javaadmin.system.mapper.SysUserRoleMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 启动种子数据（幂等）：admin 超管账号 + admin/common 角色 + 核心菜单树 + 绑定。
 * <p>
 * 为什么不用 Flyway 落种子数据：
 * 1) BCrypt 哈希每次随机，写死在 SQL 里意味着密码固定且不可换 —— 用 PasswordEncoder 现场生成；
 * 2) 种子数据是「业务初始化」而非「结构迁移」，职责分离（结构 Flyway / 数据 Initializer）。
 * 幂等依据：admin 用户存在即跳过（即使跳过，后续菜单变更仍由 Flyway/后台管理维护）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysMenuMapper menuMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysRoleMenuMapper roleMenuMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void run(String... args) {
        Long exists = userMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, "admin"));
        if (exists != null && exists > 0) {
            log.info("[DataInitializer] admin 用户已存在，跳过初始化");
            return;
        }

        // 1. admin 用户（默认密码 admin123，登录后可改）
        SysUser admin = new SysUser();
        admin.setUsername("admin");
        admin.setPassword(passwordEncoder.encode("admin123"));
        admin.setNickname("超级管理员");
        admin.setStatus(CommonConstants.USER_STATUS_NORMAL);
        userMapper.insert(admin);

        // 2. 角色：admin（超管，授权逻辑直通全量权限）/ common（普通，默认无菜单）
        SysRole roleAdmin = new SysRole();
        roleAdmin.setRoleName("超级管理员");
        roleAdmin.setRoleKey(CommonConstants.ROLE_ADMIN);
        roleAdmin.setSort(1);
        roleAdmin.setDataScope(1);
        roleAdmin.setStatus(0);
        roleMapper.insert(roleAdmin);

        SysRole roleCommon = new SysRole();
        roleCommon.setRoleName("普通用户");
        roleCommon.setRoleKey("common");
        roleCommon.setSort(2);
        roleCommon.setDataScope(1);
        roleCommon.setStatus(0);
        roleMapper.insert(roleCommon);

        // 3. 菜单树（目录 -> 菜单 -> 按钮权限点三段式，perms 与 @PreAuthorize 完全一致）
        //    目录：系统管理
        SysMenu sysDir = buildMenu(0L, "系统管理", CommonConstants.MENU_TYPE_DIR, "system",
                null, null, "setting", 1);
        menuMapper.insert(sysDir);

        //    菜单：用户管理
        SysMenu userMenu = buildMenu(sysDir.getId(), "用户管理", CommonConstants.MENU_TYPE_MENU,
                "user", "system/user/index", "system:user:list", "user", 1);
        menuMapper.insert(userMenu);
        SysMenu userAdd = buildMenu(userMenu.getId(), "用户新增", CommonConstants.MENU_TYPE_BUTTON,
                null, null, "system:user:add", null, 1);
        SysMenu userUpdate = buildMenu(userMenu.getId(), "用户修改", CommonConstants.MENU_TYPE_BUTTON,
                null, null, "system:user:update", null, 2);
        SysMenu userRemove = buildMenu(userMenu.getId(), "用户删除", CommonConstants.MENU_TYPE_BUTTON,
                null, null, "system:user:remove", null, 3);
        menuMapper.insert(userAdd);
        menuMapper.insert(userUpdate);
        menuMapper.insert(userRemove);

        //    菜单：角色管理
        SysMenu roleMenu = buildMenu(sysDir.getId(), "角色管理", CommonConstants.MENU_TYPE_MENU,
                "role", "system/role/index", "system:role:list", "peoples", 2);
        menuMapper.insert(roleMenu);
        SysMenu roleAdd = buildMenu(roleMenu.getId(), "角色新增", CommonConstants.MENU_TYPE_BUTTON,
                null, null, "system:role:add", null, 1);
        SysMenu roleUpdate = buildMenu(roleMenu.getId(), "角色修改", CommonConstants.MENU_TYPE_BUTTON,
                null, null, "system:role:update", null, 2);
        SysMenu roleRemove = buildMenu(roleMenu.getId(), "角色删除", CommonConstants.MENU_TYPE_BUTTON,
                null, null, "system:role:remove", null, 3);
        menuMapper.insert(roleAdd);
        menuMapper.insert(roleUpdate);
        menuMapper.insert(roleRemove);

        //    菜单：菜单管理
        SysMenu menuManage = buildMenu(sysDir.getId(), "菜单管理", CommonConstants.MENU_TYPE_MENU,
                "menu", "system/menu/index", "system:menu:list", "tree-table", 3);
        menuMapper.insert(menuManage);
        SysMenu menuAdd = buildMenu(menuManage.getId(), "菜单新增", CommonConstants.MENU_TYPE_BUTTON,
                null, null, "system:menu:add", null, 1);
        SysMenu menuUpdate = buildMenu(menuManage.getId(), "菜单修改", CommonConstants.MENU_TYPE_BUTTON,
                null, null, "system:menu:update", null, 2);
        SysMenu menuRemove = buildMenu(menuManage.getId(), "菜单删除", CommonConstants.MENU_TYPE_BUTTON,
                null, null, "system:menu:remove", null, 3);
        menuMapper.insert(menuAdd);
        menuMapper.insert(menuUpdate);
        menuMapper.insert(menuRemove);

        // 4. 绑定：admin 用户 -> admin 角色；admin 角色 -> 全部菜单（common 角色留空，教学演示 403 用）
        SysUserRole adminRoleLink = new SysUserRole();
        adminRoleLink.setUserId(admin.getId());
        adminRoleLink.setRoleId(roleAdmin.getId());
        userRoleMapper.insert(adminRoleLink);

        for (SysMenu menu : java.util.List.of(sysDir, userMenu, userAdd, userUpdate, userRemove,
                roleMenu, roleAdd, roleUpdate, roleRemove, menuManage, menuAdd, menuUpdate, menuRemove)) {
            SysRoleMenu roleMenuLink = new SysRoleMenu();
            roleMenuLink.setRoleId(roleAdmin.getId());
            roleMenuLink.setMenuId(menu.getId());
            roleMenuMapper.insert(roleMenuLink);
        }

        log.info("[DataInitializer] 种子数据初始化完成：admin/admin123（超管），common 角色（无权限）");
    }

    private SysMenu buildMenu(Long parentId, String menuName, Integer menuType,
                              String path, String component, String perms,
                              String icon, Integer orderNum) {
        SysMenu menu = new SysMenu();
        menu.setParentId(parentId);
        menu.setMenuName(menuName);
        menu.setMenuType(menuType);
        menu.setPath(path);
        menu.setComponent(component);
        menu.setPerms(perms);
        menu.setIcon(icon);
        menu.setOrderNum(orderNum);
        menu.setVisible(0);
        menu.setStatus(0);
        return menu;
    }
}