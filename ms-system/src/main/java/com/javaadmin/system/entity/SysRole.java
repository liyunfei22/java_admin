package com.javaadmin.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.javaadmin.core.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 角色（sys_role）：权限的聚合单位，用户 ↔ 角色 ↔ 菜单（权限点）三层挂接。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_role")
public class SysRole extends BaseEntity {

    /** 角色名称（中文展示） */
    private String roleName;

    /** 角色标识（英文编码，如 admin / common，@PreAuthorize 校验用） */
    private String roleKey;

    private Integer sort;

    /** 数据权限：1 全部 / 2 本部门及以下 / 3 本部门 / 4 仅本人 */
    private Integer dataScope;

    /** 0 正常 / 1 停用 */
    private Integer status;

    private String remark;
}