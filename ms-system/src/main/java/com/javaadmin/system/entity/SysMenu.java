package com.javaadmin.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.javaadmin.core.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 菜单/权限点（sys_menu）。
 * <p>一张表同时承担三个职责（对应 menu_type）：
 *   1 目录：前端布局的顶级分组（parent_id 为树的必要条件）
 *   2 菜单：前端可路由页面（path + component 供 Vue 动态路由）
 *   3 按钮：纯权限点（perms 如 system:user:list，不渲染路由）
 * <p>学什么：RBAC 的"权限点"落库方式——菜单表即权限表，
 * 动态菜单接口(M2)直接由此表定制前端可见结构。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_menu")
public class SysMenu extends BaseEntity {

    /** 父菜单 id，根为 0 */
    private Long parentId;

    private String menuName;

    /** 1 目录 / 2 菜单 / 3 按钮 */
    private Integer menuType;

    /** 路由地址 */
    private String path;

    /** 前端组件路径（import.meta.glob 按它懒加载） */
    private String component;

    /** 权限标识（按钮/接口级，如 system:user:add） */
    private String perms;

    private String icon;

    private Integer orderNum;

    /** 0 可见 / 1 隐藏 */
    private Integer visible;

    /** 0 正常 / 1 停用 */
    private Integer status;
}