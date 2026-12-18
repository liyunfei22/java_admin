package com.javaadmin.system.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户出参 VO：无 password（脱敏是一等公民），id 序列化后是字符串（Jackson 全局 Long→String）。
 */
@Data
public class SysUserVO {

    private Long id;
    private String username;
    private String nickname;
    private String email;
    private String phone;
    private Integer status;
    private LocalDateTime createTime;

    /** 角色 id 列表（列表页展示/编辑回显用；M2 赋角色） */
    private List<Long> roleIds;
}