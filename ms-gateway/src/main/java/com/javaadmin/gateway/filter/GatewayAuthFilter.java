package com.javaadmin.gateway.filter;

import com.javaadmin.core.result.ResultCode;
import com.javaadmin.redis.constant.RedisKeys;
import com.javaadmin.redis.service.RedisService;
import com.javaadmin.security.token.JwtTokenProvider;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.Set;

/**
 * 网关全局认证过滤器 —— 微服务体系里「唯一鉴权点」：
 * <pre>
 * 白名单（免认证）：验证码/登录/刷新/配置演示（登录本身不能要求已登录）
 * 其余路径：
 *   1) 提取 Authorization: Bearer → 公钥验签（RS256，verify-only 模式不持私钥）
 *   2) Redis 会话白名单存在性校验（登出/踢人/过期的 token 在此失效 → 401）
 *   3) 注入 X-User-Id / X-Username / X-Jti 转发下游，并「剥离」客户端伪造的同名头
 * 下游（auth/system）只信任网关注入的头重建登录态——职责单一，服务端不再重复验签。
 * ⚠️ 教学注：用户的同步 Redis 调用此处可接受（每请求一次 0.1ms 级），
 * 生产网关可用 WebFlux 响应式客户端替代避免阻塞事件循环。
 * </pre>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GatewayAuthFilter implements GlobalFilter, Ordered {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final Set<String> WHITELIST = Set.of(
            "/auth/captcha", "/auth/login", "/auth/refresh", "/auth/demo-config");

    private final JwtTokenProvider tokenProvider;
    private final RedisService redisService;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getPath().value();
        if (WHITELIST.contains(path)) {
            return chain.filter(exchange);
        }

        String authorization = exchange.getRequest().getHeaders().getFirst("Authorization");
        if (authorization == null || !authorization.startsWith(BEARER_PREFIX)) {
            return unauthorized(exchange);
        }

        try {
            Claims claims = tokenProvider.parse(authorization.substring(BEARER_PREFIX.length()));
            Long userId = ((Number) claims.get("uid")).longValue();
            String username = claims.getSubject();
            String jti = claims.get("jti", String.class);

            // 会话白名单：键存在才算有效登录（可吊销的关键一环）
            if (!redisService.hasKey(RedisKeys.LOGIN_SESSION_PREFIX + jti)) {
                return unauthorized(exchange);
            }

            // 剥离客户端伪造头 + 注入可信身份头
            ServerHttpRequest mutated = exchange.getRequest().mutate()
                    .headers(headers -> {
                        headers.remove("X-User-Id");
                        headers.remove("X-Username");
                        headers.remove("X-Jti");
                        headers.add("X-User-Id", String.valueOf(userId));
                        headers.add("X-Username", username);
                        headers.add("X-Jti", jti);
                    })
                    .build();
            return chain.filter(exchange.mutate().request(mutated).build());
        } catch (Exception e) {
            log.debug("网关认证失败: {}", e.getMessage());
            return unauthorized(exchange);
        }
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange) {
        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String body = "{\"code\":" + ResultCode.UNAUTHORIZED.getCode()
                + ",\"msg\":\"" + ResultCode.UNAUTHORIZED.getMsg() + "\"}";
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        return exchange.getResponse().writeWith(
                Mono.just(exchange.getResponse().bufferFactory().wrap(bytes)));
    }

    @Override
    public int getOrder() {
        return -100; // 尽早执行（GlobalFilter 顺序：越小越先）
    }
}