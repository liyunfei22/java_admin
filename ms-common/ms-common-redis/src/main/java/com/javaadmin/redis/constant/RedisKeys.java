package com.javaadmin.redis.constant;

/**
 * Redis 键空间约定 —— 与 docs/architecture.md「Redis 键空间设计」一一对应。
 * <p>命名规范：业务域:对象:{id}，如 login:session:{jti}。
 * 键是跨服务共享的契约（M3 起 gateway/auth/system 三服务共同读写），必须集中管理。
 */
public final class RedisKeys {

    private RedisKeys() {
    }

    public static final String CAPTCHA_PREFIX = "captcha:code:";
    public static final String LOGIN_FAIL_PREFIX = "login:fail:";
    public static final String LOGIN_LOCK_PREFIX = "login:lock:";

    /** 会话白名单：key=login:session:{jti}，value=userId，TTL=access 30min；登出/踢人=删除，校验请求时存在才放行 */
    public static final String LOGIN_SESSION_PREFIX = "login:session:";

    /** refresh 有效性：key=login:refresh:{rtJti}，TTL=7d，旋转式（每次刷新旧 refresh 立即失效） */
    public static final String LOGIN_REFRESH_PREFIX = "login:refresh:";

    /** 用户活跃会话集合（SET 存全部 jti）：踢人/顶号/改密时遍历删除对应会话 */
    public static final String LOGIN_UID_PREFIX = "login:uid:";

    /** 权限缓存：key=auth:perms:{userId}，value=权限码 JSON 数组，TTL=12h，miss 则 DB 懒加载 */
    public static final String AUTH_PERMS_PREFIX = "auth:perms:";

    /** 动态菜单缓存：key=auth:menus:{userId}，value=菜单树 JSON，TTL=12h */
    public static final String AUTH_MENUS_PREFIX = "auth:menus:";

    /** 防重复提交（下单第一道闸）：key=lock:prevent:repeat:{userId}:{scene}，SETNX 30s */
    public static final String LOCK_PREVENT_REPEAT = "lock:prevent:repeat:";

    /** 商品详情缓存：key=product:detail:{id}，TTL=30min（Cache-Aside + 删除策略） */
    public static final String PRODUCT_DETAIL_PREFIX = "product:detail:";
}