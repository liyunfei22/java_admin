package com.javaadmin.system.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class SysMenuDTO {

    private Long id;

    /** 父菜单 id，根为 0 */
    private Long parentId;

    @NotBlank(message = "菜单名称不能为空")
    private String menuName;

    /** 1 目录 / 2 菜单 / 3 按钮 */
    private Integer menuType;

    private String path;

    private String component;

    private String perms;

    private String icon;

    private Integer orderNum;

    private Integer visible;

    private Integer status;
}