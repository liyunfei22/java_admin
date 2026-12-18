package com.javaadmin.auth.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * refresh token 入参（旋转式：每用一次旧 refresh 立即作废，防重放）。
 */
@Data
public class RefreshDTO {

    @NotBlank(message = "refreshToken 不能为空")
    private String refreshToken;
}