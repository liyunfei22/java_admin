package com.javaadmin.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.javaadmin.system.entity.SysUser;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * Mapper 层：BaseMapper 提供单表 CRUD（可读性优先），复杂查询用 @Select 注解或 XML。
 * 学什么：MyBatis-Plus 的「约定优于配置」——接口继承 BaseMapper 即可获得全部单表操作，
 * 比手写 XML 少 80% 样板代码；分页/乐观锁由拦截器透明生效。
 */
public interface SysUserMapper extends BaseMapper<SysUser> {

    /** 用户角色标识集合（授权判定用） */
    @Select("""
            SELECT DISTINCT r.role_key FROM sys_role r
            INNER JOIN sys_user_role ur ON r.id = ur.role_id
            WHERE ur.user_id = #{userId} AND r.status = 0 AND r.deleted = 0
            """)
    List<String> selectRoleKeysByUserId(Long userId);

    /** 用户权限码集合：user → role → menu 三层挂接，按钮级权限点来自 perms */
    @Select("""
            SELECT DISTINCT m.perms FROM sys_menu m
            INNER JOIN sys_role_menu rm ON m.id = rm.menu_id
            INNER JOIN sys_role r ON r.id = rm.role_id
            INNER JOIN sys_user_role ur ON ur.role_id = r.id
            WHERE ur.user_id = #{userId} AND r.status = 0 AND r.deleted = 0
              AND m.status = 0 AND m.deleted = 0 AND m.perms IS NOT NULL AND m.perms <> ''
            """)
    List<String> selectPermsByUserId(Long userId);

    /** 全量权限码（超管 admin 直通，免查三层关联） */
    @Select("""
            SELECT DISTINCT perms FROM sys_menu
            WHERE perms IS NOT NULL AND perms <> '' AND deleted = 0 AND status = 0
            """)
    List<String> selectAllPerms();
}