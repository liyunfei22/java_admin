package com.javaadmin.system.service;

import com.javaadmin.system.entity.SysMenu;
import com.javaadmin.system.vo.SysMenuVO;

import java.util.List;

/**
 * 用户侧菜单/权限查询：登录后个人信息与动态路由（前端 router.addRoute 的数据源）。
 */
public interface UserRouteService {

    /** 当前用户可见的菜单树（仅目录/菜单类型，不含按钮）——按权限过滤，admin 全量 */
    List<SysMenuVO> getUserMenus(Long userId);
}