package com.javaadmin.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 用户-角色关联（sys_user_role）。
 * <p>关联表用独立自增主键 + (user_id, role_id) 唯一键：MyBatis-Plus 不内置联合主键
 * 支持，独立主键让 BaseMapper 的 getById/removeById 开箱即用（工程上的务实取舍）。
 */
@Data
@TableName("sys_user_role")
public class SysUserRole {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long roleId;
}