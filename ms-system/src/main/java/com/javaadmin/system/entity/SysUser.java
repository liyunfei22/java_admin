package com.javaadmin.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.javaadmin.core.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 系统用户（sys_user）。
 * <p>学什么：Entity 与表一一对应、不做逻辑；对外永远用 VO（password 不出网）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_user")
public class SysUser extends BaseEntity {

    /** 登录名 */
    private String username;

    /** 密码（BCrypt 哈希，永不出现在 VO/日志） */
    private String password;

    private String nickname;

    private String email;

    private String phone;

    /** 状态：0 正常 / 1 禁用（CommonConstants.USER_STATUS_*） */
    private Integer status;

    /** 部门 id（数据权限预留） */
    private Long deptId;
}