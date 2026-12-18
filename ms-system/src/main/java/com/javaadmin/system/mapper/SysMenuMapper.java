package com.javaadmin.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.javaadmin.system.entity.SysMenu;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface SysMenuMapper extends BaseMapper<SysMenu> {

    /** 普通用户可见菜单（目录+菜单，不含按钮）：user → role → menu JOIN，去重 */
    @Select("""
            SELECT DISTINCT m.* FROM sys_menu m
            INNER JOIN sys_role_menu rm ON m.id = rm.menu_id
            INNER JOIN sys_role r ON r.id = rm.role_id
            INNER JOIN sys_user_role ur ON ur.role_id = r.id
            WHERE ur.user_id = #{userId} AND m.menu_type IN (1,2) AND m.visible = 0
              AND m.status = 0 AND m.deleted = 0 AND r.status = 0 AND r.deleted = 0
            ORDER BY m.order_num
            """)
    List<SysMenu> selectVisibleMenusByUserId(Long userId);

    /** admin 全量可见菜单 */
    @Select("""
            SELECT DISTINCT * FROM sys_menu
            WHERE menu_type IN (1,2) AND visible = 0 AND status = 0 AND deleted = 0
            ORDER BY order_num
            """)
    List<SysMenu> selectAdminVisibleMenus();
}