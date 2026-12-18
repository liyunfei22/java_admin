package com.javaadmin.system.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 用户入参 DTO（请求体）。
 * <p>学什么：
 * 1) 入参校验放在 DTO 上（Jakarta Validation），Controller 只需 @Valid——校验规则跟着契约走；
 * 2) 密码只在创建/修改密码时赋值：createdAt 时空则禁止，update 时空则不改密码（Service 判断）；
 * 3) DTO 可含 id（更新时定位），出参用 VO 隔离 entity（password 永不出网）。
 */
@Data
public class SysUserDTO {

    /** 更新时必传；创建时忽略 */
    private Long id;

    @NotBlank(message = "登录名不能为空")
    @Size(min = 3, max = 50, message = "登录名长度需在 3-50 之间")
    private String username;

    @Size(min = 6, max = 20, message = "密码长度需在 6-20 之间")
    private String password;

    private String nickname;

    @Email(message = "邮箱格式不正确")
    private String email;

    private String phone;

    /** 0 正常 / 1 禁用 */
    private Integer status;
}