package com.javaadmin.system.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SysRoleVO {

    private Long id;
    private String roleName;
    private String roleKey;
    private Integer sort;
    private Integer dataScope;
    private Integer status;
    private String remark;
    private LocalDateTime createTime;
}