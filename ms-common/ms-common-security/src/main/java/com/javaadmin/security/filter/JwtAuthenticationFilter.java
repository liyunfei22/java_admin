package com.javaadmin.security.filter;

import com.javaadmin.redis.constant.RedisKeys;
import com.javaadmin.redis.service.RedisService;
import com.javaadmin.security.model.LoginUser;
import com.javaadmin.security.service.PermissionAuthorityService;
import com.javaadmin.security.token.JwtTokenProvider;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;

/**
 * JWT 认证过滤器（Servlet 服务统一装配）：从 Authorization: Bearer 提取 token → 验签 →
 * 校验 Redis 会话白名单 → 懒加载权限 → 构建 SecurityContext。
 * <pre>
 * 职责边界（只认证、不授权）：
 *   - 认证失败（签名错/过期/会话不存在）：不抛异常，直接放行——由 AuthenticationEntryPoint 统一回 401 JSON；
 *   - 授权（hasAuthority）交给 @PreAuthorize + AccessDeniedHandler（403 JSON）。
 * 每请求一次 Redis GET：登录会话存在性 + 权限缓存——两个命令都在 0.1ms 级，比每请求查 DB 快一个数量级。
 * </pre>
 */
@Slf4j
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtTokenProvider tokenProvider;
    private final RedisService redisService;
    private final PermissionAuthorityService permissionAuthorityService;

    public JwtAuthenticationFilter(JwtTokenProvider tokenProvider,
                                   RedisService redisService,
                                   PermissionAuthorityService permissionAuthorityService) {
        this.tokenProvider = tokenProvider;
        this.redisService = redisService;
        this.permissionAuthorityService = permissionAuthorityService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String authorization = request.getHeader("Authorization");
        if (authorization != null && authorization.startsWith(BEARER_PREFIX)) {
            String token = authorization.substring(BEARER_PREFIX.length());
            try {
                Claims claims = tokenProvider.parse(token);
                Long userId = ((Number) claims.get("uid")).longValue();
                String jti = claims.get("jti", String.class);

                // 会话白名单校验：登出/踢人后会话键被删，此处即失效（可吊销 JWT 的关键一环）
                if (redisService.hasKey(RedisKeys.LOGIN_SESSION_PREFIX + jti)) {
                    Set<String> perms = permissionAuthorityService.getAuthorities(userId);
                    LoginUser loginUser = new LoginUser(userId, claims.getSubject(), perms);
                    SecurityContextHolder.getContext().setAuthentication(
                            new UsernamePasswordAuthenticationToken(loginUser, null, loginUser.getAuthorities()));
                }
            } catch (Exception e) {
                // 签名错误/过期/Redis 异常：放行交给 entryPoint 返回 401，日志不泄露 token 内容
                log.debug("JWT 认证失败: {}", e.getMessage());
            }
        }
        filterChain.doFilter(request, response);
    }
}