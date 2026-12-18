package com.javaadmin.api.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 登录日志跨服务 DTO：auth（无库服务）经 Feign 交给 system 落库。
 */
@Data
public class LoginLogDTO implements Serializable {

    private String username;
    private String ip;
    private String browser;
    private String os;

    /** 0 成功 / 1 失败 */
    private Integer status;

    private String msg;

    private LocalDateTime loginTime;
}