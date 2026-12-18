package com.javaadmin.auth.service.impl;

import com.javaadmin.api.dto.LoginLogDTO;
import com.javaadmin.api.dto.UserAuthDTO;
import com.javaadmin.api.feign.UserRpcClient;
import com.javaadmin.auth.dto.LoginDTO;
import com.javaadmin.auth.dto.RefreshDTO;
import com.javaadmin.auth.service.AuthService;
import com.javaadmin.auth.vo.CaptchaVO;
import com.javaadmin.auth.vo.LoginResultVO;
import com.javaadmin.core.constant.CommonConstants;
import com.javaadmin.core.exception.BusinessException;
import com.javaadmin.core.result.ResultCode;
import com.javaadmin.redis.constant.RedisKeys;
import com.javaadmin.redis.service.RedisService;
import com.javaadmin.security.token.JwtTokenProvider;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

/**
 * 认证服务实现（M3：零库 + Feign）。
 * <pre>
 * M2 → M3 的变化（教学要点）：
 * - userMapper.selectOne → Feign loadByUsername（跨服务调用，契约化）
 * - 登录日志本地落库 → Feign saveLoginLog（auth 无库，职责委托）
 * - 每次登录多一次 RPC 往返：一次 1~3ms，换来服务边界清晰——微服务的基本账
 * 其余安全设计原样保留：验证码一次一用 / 失败 5 次锁定 / 防枚举统一报错 /
 * 会话白名单可吊销 / refresh 旋转。
 * </pre>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final long FAIL_WINDOW_MINUTES = 15;
    private static final long LOCK_MINUTES = 30;
    private static final int MAX_FAIL_COUNT = 5;

    private final UserRpcClient userRpcClient;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;
    private final RedisService redisService;

    @Override
    public CaptchaVO captcha() {
        // ⚠️ 坑：ArithmeticCaptcha 依赖 Nashorn（JDK 15+ 移除）→ 用 SpecCaptcha
        com.wf.captcha.SpecCaptcha captcha = new com.wf.captcha.SpecCaptcha(130, 48, 4);
        String uuid = java.util.UUID.randomUUID().toString().replace("-", "");
        redisService.set(RedisKeys.CAPTCHA_PREFIX + uuid, captcha.text(), 5, TimeUnit.MINUTES);
        return new CaptchaVO(uuid, captcha.toBase64());
    }

    @Override
    public LoginResultVO login(LoginDTO dto, String ip) {
        // 1. 验证码：取一次即删（防重放）
        String captchaKey = RedisKeys.CAPTCHA_PREFIX + dto.getCaptchaKey();
        String captchaCode = redisService.get(captchaKey).orElseThrow(
                () -> new BusinessException(ResultCode.BAD_REQUEST, "验证码已过期，请刷新"));
        redisService.delete(captchaKey);
        if (!captchaCode.equalsIgnoreCase(dto.getCaptchaCode())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "验证码错误");
        }

        // 2. 失败锁定检查
        String failKey = RedisKeys.LOGIN_FAIL_PREFIX + dto.getUsername() + ":" + ip;
        String lockKey = RedisKeys.LOGIN_LOCK_PREFIX + dto.getUsername() + ":" + ip;
        if (redisService.hasKey(lockKey)) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "失败次数过多，账号已锁定 " + LOCK_MINUTES + " 分钟");
        }

        // 3. 经 Feign（Sentinel 熔断）取用户认证信息；降级响应 → 友好提示
        com.javaadmin.core.result.R<UserAuthDTO> rpc = userRpcClient.loadByUsername(dto.getUsername());
        if (rpc == null || rpc.getCode() != ResultCode.SUCCESS.getCode()) {
            String msg = rpc == null ? "认证依赖的用户服务暂不可用，请稍后重试" : rpc.getMsg();
            saveLoginLog(dto.getUsername(), ip, 1, msg);
            throw new BusinessException(ResultCode.FAIL.getCode(), msg);
        }
        UserAuthDTO user = rpc.getData();

        // 4. 密码比对（用户不存在与密码错统一提示，防枚举）
        if (user == null || !passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            long failedTimes = redisService.incrementAndExpire(failKey, FAIL_WINDOW_MINUTES, TimeUnit.MINUTES);
            if (failedTimes >= MAX_FAIL_COUNT) {
                redisService.set(lockKey, "1", LOCK_MINUTES, TimeUnit.MINUTES);
                redisService.delete(failKey);
            }
            saveLoginLog(dto.getUsername(), ip, 1, "用户名或密码错误");
            throw new BusinessException(ResultCode.PASSWORD_ERROR);
        }

        // 5. 状态校验
        if (user.getStatus() != null && user.getStatus() != CommonConstants.USER_STATUS_NORMAL) {
            throw new BusinessException(ResultCode.USER_DISABLED);
        }

        // 6. 成功：清计数、签发、写会话，登录日志委托 system（失败不阻断登录）
        redisService.delete(failKey);
        redisService.delete(lockKey);
        LoginResultVO result = issueTokens(user.getId(), user.getUsername());
        saveLoginLog(user.getUsername(), ip, 0, "登录成功");
        return result;
    }

    @Override
    public void logout(String jti) {
        if (!StringUtils.hasText(jti)) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        String sessionValue = redisService.get(RedisKeys.LOGIN_SESSION_PREFIX + jti).orElse("0");
        redisService.delete(RedisKeys.LOGIN_SESSION_PREFIX + jti);
        // 从用户活跃会话集合移除（踢人依赖集合完整性）；值格式 "{userId}"
        try {
            redisService.setRemove(RedisKeys.LOGIN_UID_PREFIX + Long.valueOf(sessionValue), jti);
        } catch (NumberFormatException ignored) {
            // 会话已不存在时宽容处理
        }
    }

    @Override
    public LoginResultVO refresh(RefreshDTO dto) {
        Claims claims = tokenProvider.parse(dto.getRefreshToken());
        String rtJti = claims.get("jti", String.class);
        String rtValue = redisService.get(RedisKeys.LOGIN_REFRESH_PREFIX + rtJti)
                .orElseThrow(() -> new BusinessException(ResultCode.UNAUTHORIZED, "refreshToken 已失效，请重新登录"));
        Long userId = Long.valueOf(rtValue.substring(0, rtValue.indexOf(":")));
        String oldAccessJti = rtValue.substring(rtValue.indexOf(":") + 1);

        // 旋转式：旧 refresh + 旧 access 会话一并作废，再发全新双 token
        redisService.delete(RedisKeys.LOGIN_REFRESH_PREFIX + rtJti);
        redisService.delete(RedisKeys.LOGIN_SESSION_PREFIX + oldAccessJti);
        redisService.setRemove(RedisKeys.LOGIN_UID_PREFIX + userId, oldAccessJti);

        LoginResultVO result = issueTokens(userId, claims.getSubject());
        saveLoginLog(claims.getSubject(), "refresh", 0, "token 刷新");
        return result;
    }

    /** 签发双 token + 写 Redis 会话；refresh 键值 = "{userId}:{accessJti}"（供旋转时定位旧 access） */
    private LoginResultVO issueTokens(Long userId, String username) {
        JwtTokenProvider.Token access = tokenProvider.accessToken(userId, username);
        JwtTokenProvider.Token refresh = tokenProvider.refreshToken(userId, username);

        redisService.set(RedisKeys.LOGIN_SESSION_PREFIX + access.jti(),
                String.valueOf(userId), tokenProvider.accessExpireMs(), TimeUnit.MILLISECONDS);
        redisService.set(RedisKeys.LOGIN_REFRESH_PREFIX + refresh.jti(),
                userId + ":" + access.jti(), tokenProvider.refreshExpireMs(), TimeUnit.MILLISECONDS);
        redisService.setAdd(RedisKeys.LOGIN_UID_PREFIX + userId, access.jti());

        return LoginResultVO.builder()
                .accessToken(access.value())
                .refreshToken(refresh.value())
                .expiresIn(tokenProvider.accessExpireMs() / 1000)
                .build();
    }

    /** 登录日志：委托 system 落库（auth 零库）；降级/失败不影响主流程 */
    private void saveLoginLog(String username, String ip, int status, String msg) {
        try {
            LoginLogDTO dto = new LoginLogDTO();
            dto.setUsername(username);
            dto.setIp(ip);
            dto.setStatus(status);
            dto.setMsg(msg);
            dto.setLoginTime(LocalDateTime.now());
            userRpcClient.saveLoginLog(dto);
        } catch (Exception e) {
            log.warn("登录日志落库失败（不影响登录主流程）: {}", e.getMessage());
        }
    }
}