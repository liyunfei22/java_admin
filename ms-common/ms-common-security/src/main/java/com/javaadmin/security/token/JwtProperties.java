package com.javaadmin.security.token;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * JWT 配置（javaadmin.jwt.*）。
 * <p>密钥约定：RSA 密钥对由 JwtKeyStore 管理（默认 ~/.javaadmin/jwt/，首启自动生成、落盘复用），
 * 不在配置里内嵌长 base64（手工复制易丢字符；生产走 KMS/配置中心加密）。
 * M3 拆 auth 服务后：auth 持私钥签发、gateway 持公钥验签，两服务共享同一 keyDir。
 */
@Data
@ConfigurationProperties(prefix = "javaadmin.jwt")
public class JwtProperties {

    /**
     * 是否启用该服务的 JWT 组件（system 已无签发/验签职责时置 false，避免无谓生成密钥）。
     */
    private boolean enabled = true;

    /**
     * 仅验签模式（网关使用）：只读公钥验签，不生成密钥、不签发 token。
     * M3 拆 auth 后：auth 持完整密钥对签发；gateway 验签只读公钥——私钥不出服务边界。
     */
    private boolean verifyOnly = false;

    /** 密钥对存放目录（auth/gateway 共享同一 keyDir，开发机即共享密钥对） */
    private String keyDir = System.getProperty("user.home") + "/.javaadmin/jwt";

    /** access token 有效期（毫秒），默认 30 分钟 */
    private long accessExpire = 30 * 60 * 1000L;

    /** refresh token 有效期（毫秒），默认 7 天 */
    private long refreshExpire = 7 * 24 * 60 * 60 * 1000L;
}