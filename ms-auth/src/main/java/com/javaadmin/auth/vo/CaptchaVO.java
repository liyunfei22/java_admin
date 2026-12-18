package com.javaadmin.auth.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 验证码出参：uuid 是 Redis 中的键（表单回传），img 是 base64 PNG 图片。
 */
@Data
@AllArgsConstructor
public class CaptchaVO {

    private String uuid;
    private String img;
}