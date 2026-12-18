package com.javaadmin.system.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 菜单出参 VO：树形结构（children 递归嵌套，前端菜单树/下拉树直接用）。
 */
@Data
public class SysMenuVO {

    private Long id;
    private Long parentId;
    private String menuName;
    private Integer menuType;
    private String path;
    private String component;
    private String perms;
    private String icon;
    private Integer orderNum;
    private Integer visible;
    private Integer status;

    /** 子节点（叶子为空列表，前端渲染更友好） */
    private List<SysMenuVO> children = new ArrayList<>();
}