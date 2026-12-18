package com.javaadmin.security.filter;

import com.javaadmin.redis.service.RedisService;
import com.javaadmin.security.model.LoginUser;
import com.javaadmin.security.service.PermissionAuthorityService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.io.IOException;
import java.util.Set;

/**
 * M3 起服务内信任网关注入的身份头（X-User-Id/X-Username），只做「身份重建 + 权限加载」。
 * <pre>
 * 安全模型（与架构文档一致）：
 *   gateway 负责验签与会话校验（唯一可信任的鉴权点）→ 注入头 → 剥离客户端伪造头；
 *   service 只按头重建 SecurityContext（不重复验签，性能与职责双赢）。
 * 注意：本过滤器不校验头真伪——信任来源是「部署边界」（业务服务不暴露宿主端口）；
 * 若未来服务直连外部，需回退到 Authorization 验签模式（JwtAuthenticationFilter）。
 * </pre>
 */
public class HeaderAuthenticationFilter extends OncePerRequestFilter {

    public static final String HEADER_USER_ID = "X-User-Id";
    public static final String HEADER_USERNAME = "X-Username";

    /** 会话 jti（网关注入，auth 服务登出/踢人时用于定位会话键） */
    public static final String HEADER_JTI = "X-Jti";

    private final PermissionAuthorityService permissionAuthorityService;

    public HeaderAuthenticationFilter(PermissionAuthorityService permissionAuthorityService) {
        this.permissionAuthorityService = permissionAuthorityService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String userId = request.getHeader(HEADER_USER_ID);
        if (StringUtils.hasText(userId)) {
            try {
                Long uid = Long.valueOf(userId);
                Set<String> perms = permissionAuthorityService.getAuthorities(uid);
                LoginUser loginUser = new LoginUser(uid, request.getHeader(HEADER_USERNAME), perms);
                SecurityContextHolder.getContext().setAuthentication(
                        new UsernamePasswordAuthenticationToken(loginUser, null, loginUser.getAuthorities()));
            } catch (Exception e) {
                // 头解析失败/权限加载异常：不建立认证（由 entryPoint 返回 401），日志仅警告
                // 注意：OncePerRequestFilter.logger 是 commons-logging，debug(msg, obj) 第二参只能是 Throwable
                logger.debug("身份头解析失败: " + e.getMessage());
            }
        }
        filterChain.doFilter(request, response);
    }
}