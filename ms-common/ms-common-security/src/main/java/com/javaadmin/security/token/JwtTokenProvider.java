package com.javaadmin.security.token;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;

import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.Date;
import java.util.UUID;

/**
 * JWT 令牌服务（RS256）。
 * <pre>
 * payload 约定（与架构文档一致）：sub=username、uid、jti（会话唯一 id）、iat、exp。
 * 关键安全点：**不做权限放进 token**——修改权限后要实时生效，权限数据在服务端
 * 按需加载（Redis 缓存），token 里只有身份标识；若把权限塞进 token，
 * 改权限必须等 token 过期才生效（企业安全评审一票否决项）。
 * </pre>
 * 学什么：JWT 不是加密是签名——payload 可被任何人解码（base64），所以绝不放敏感数据；
 * 「无状态」的代价是「默认无法吊销」，本项目用 Redis 会话白名单补足（可登出/踢人）。
 * 密钥来源：JwtKeyStore（本地文件持久化），构造时注入。
 */
public class JwtTokenProvider {

    private final PrivateKey privateKey;
    private final PublicKey publicKey;
    private final long accessExpire;
    private final long refreshExpire;

    public JwtTokenProvider(PrivateKey privateKey, PublicKey publicKey,
                            long accessExpire, long refreshExpire) {
        this.privateKey = privateKey;
        this.publicKey = publicKey;
        this.accessExpire = accessExpire;
        this.refreshExpire = refreshExpire;
    }

    public Token token(String jti, Long userId, String username, long expire) {
        if (privateKey == null) {
            throw new IllegalStateException("verify-only 模式不可签发 token（私钥不可用）");
        }
        Date now = new Date();
        String token = Jwts.builder()
                .subject(username)
                .claim("uid", userId)
                .claim("jti", jti)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expire))
                .signWith(privateKey, Jwts.SIG.RS256)
                .compact();
        return new Token(token, jti);
    }

    public Token accessToken(Long userId, String username) {
        return token(randomJti(), userId, username, accessExpire);
    }

    public Token refreshToken(Long userId, String username) {
        return token(randomJti(), userId, username, refreshExpire);
    }

    /**
     * 解析并验签；成功返回 Claims。签名不合法/过期/alg 混淆均抛 JwtException。
     * 安全点：jjwt 的 verifyWith 强制按公钥算法验签，天然防「alg:none → 换成对称密钥」算法混淆攻击。
     */
    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(publicKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public long accessExpireMs() {
        return accessExpire;
    }

    public long refreshExpireMs() {
        return refreshExpire;
    }

    private String randomJti() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    /** 访问令牌与解密后的 jti（后续 Redis 会话键用它做 key） */
    public record Token(String value, String jti) {
    }
}