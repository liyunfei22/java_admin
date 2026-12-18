package com.javaadmin.system.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.javaadmin.core.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 登录日志（sys_login_log）：M3 起由 auth 服务经 Feign RPC 落库（auth 为零库服务）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_login_log")
public class SysLoginLog extends BaseEntity {

    private String username;

    private String ip;

    private String browser;

    private String os;

    /** 0 成功 / 1 失败 */
    private Integer status;

    private String msg;

    private LocalDateTime loginTime;
}