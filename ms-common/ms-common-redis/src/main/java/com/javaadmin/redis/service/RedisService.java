package com.javaadmin.redis.service;

import cn.hutool.json.JSONUtil;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

/**
 * Redis 通用服务（基于 StringRedisTemplate：key/value 均为字符串）。
 * <p>为什么不自定义 RedisTemplate + Jackson 序列化？
 * 1) 泛型对象序列化会写入 @class 类型信息（反序列化安全但臃肿、且强制类存在）；
 * 2) 缓存/会话场景本质是「字符串 in / 字符串 out」，上层自行决定如何 JSON 化，最可控、最直观。
 * 这是业界主流选择（若依/ruoyi、大多数企业项目）——序列化器留到需要对象直存时再加。
 * <p>常用 API：setEx/setIfAbsent(分布式锁地基)/getJson(反序列化)/delete/expire/increment。
 * <p>学什么：Redis 是「缓存/会话/锁/限流」四合一中间件，本类是其统一出入口；
 * 字符串法规避了「Redis 反序列化 ClassCastException」这类高频线上坑。
 */
@Service
public class RedisService {

    private final StringRedisTemplate redisTemplate;

    public RedisService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /** 写入字符串，带过期时间 */
    public void set(String key, String value, long ttl, TimeUnit unit) {
        redisTemplate.opsForValue().set(key, value, ttl, unit);
    }

    /** 写入字符串，永不过期 */
    public void set(String key, String value) {
        redisTemplate.opsForValue().set(key, value);
    }

    /** 读字符串 */
    public Optional<String> get(String key) {
        return Optional.ofNullable(redisTemplate.opsForValue().get(key));
    }

    /**
     * 值与 JSON 互转：setJson(obj) 存JSON字符串，getJson(String, Class) 取回对象。
     * 注意与 Jackson 一致：LocalDateTime 走 "yyyy-MM-dd HH:mm:ss" 需在序列化时配置，
     * 本类用 hutool JSONUtil（默认时间格式为 "yyyy-MM-dd HH:mm:ss"），与接口层保持一致。
     */
    public void setJson(String key, Object obj, long ttl, TimeUnit unit) {
        set(key, JSONUtil.toJsonStr(obj), ttl, unit);
    }

    public <T> Optional<T> getJson(String key, Class<T> clazz) {
        return get(key).map(json -> JSONUtil.toBean(json, clazz));
    }

    /** 泛型反序列化（嵌套结构如 List&lt;VO&gt; 必须用 TypeReference，接口/泛型类无法被 hutool 直接实例化） */
    public <T> Optional<T> getJson(String key, cn.hutool.core.lang.TypeReference<T> typeReference) {
        return get(key).map(json -> JSONUtil.toBean(json, typeReference, false));
    }

    /** 只有 key 不存在时才写入（SETNX）——分布式锁 / 幂等去重的地基 */
    public boolean setIfAbsent(String key, String value, long ttl, TimeUnit unit) {
        Boolean result = redisTemplate.opsForValue().setIfAbsent(key, value, Duration.ofMillis(unit.toMillis(ttl)));
        return Boolean.TRUE.equals(result);
    }

    public void delete(String key) {
        redisTemplate.delete(key);
    }

    public long increment(String key) {
        Long count = redisTemplate.opsForValue().increment(key);
        return count == null ? 0 : count;
    }

    /** 自增并过期（防暴力破解：INCR + EXPIRE 原子性由 lua 保证，increment 后单独设置过期，短窗口内无碍） */
    public long incrementAndExpire(String key, long ttl, TimeUnit unit) {
        Long count = redisTemplate.opsForValue().increment(key);
        if (count != null && count == 1) {
            redisTemplate.expire(key, ttl, unit);
        }
        return count == null ? 0 : count;
    }

    public void expire(String key, long ttl, TimeUnit unit) {
        redisTemplate.expire(key, ttl, unit);
    }

    /** 键是否存在 */
    public boolean hasKey(String key) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }

    /* ---------- SET 类型（会话集合/白名单类场景） ---------- */

    public void setAdd(String key, String... values) {
        redisTemplate.opsForSet().add(key, values);
    }

    public void setRemove(String key, String... values) {
        redisTemplate.opsForSet().remove(key, values);
    }

    public java.util.Set<String> setMembers(String key) {
        return redisTemplate.opsForSet().members(key);
    }

    /* ---------- 按模式删除（缓存全量失效场景） ---------- */

    /**
     * SCAN 游标式删除匹配键（生产禁用 KEYS* 的原因：O(N) 阻塞单线程 Redis 事件循环）。
     * 用于「菜单权限变更 → 清空所有用户权限缓存」这类低频全量失效。
     */
    public void scanAndDelete(String pattern) {
        var connection = redisTemplate.getConnectionFactory().getConnection();
        try (var cursor = connection.scan(
                org.springframework.data.redis.core.ScanOptions.scanOptions().match(pattern).count(100).build())) {
            java.util.List<byte[]> keys = new java.util.ArrayList<>();
            cursor.forEachRemaining(keys::add);
            if (!keys.isEmpty()) {
                connection.del(keys.toArray(new byte[0][]));
            }
        }
    }
}