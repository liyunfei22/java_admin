package com.javaadmin.system.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class SysRoleDTO {

    private Long id;

    @NotBlank(message = "角色名称不能为空")
    private String roleName;

    @NotBlank(message = "角色标识不能为空")
    private String roleKey;

    private Integer sort;

    /** 数据权限：1 全部 / 2 本部门及以下 / 3 本部门 / 4 仅本人 */
    private Integer dataScope;

    private Integer status;

    private String remark;
}