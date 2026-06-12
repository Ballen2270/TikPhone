package com.tikphone.common.utils;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

/**
 * Redis utility wrapper
 */
@Component
@RequiredArgsConstructor
public class RedisUtil {

    private final StringRedisTemplate redisTemplate;

    // ====== Key prefixes ======
    public static final String TOKEN_PREFIX = "tikphone:token:";
    public static final String REFRESH_PREFIX = "tikphone:refresh:";
    public static final String DICT_PREFIX = "tikphone:dict:";
    public static final String PERM_PREFIX = "tikphone:perm:";
    public static final String DASHBOARD_PREFIX = "tikphone:dashboard:";
    public static final String IDEMPOTENT_PREFIX = "tikphone:idempotent:";

    // ====== TikTok Integration ======
    public static final String TT_TOKEN_PREFIX = "tikphone:tt:token:";
    public static final String TT_STATE_PREFIX = "tikphone:tt:state:";
    public static final String TT_VIDEO_CACHE_PREFIX = "tikphone:tt:vcache:";
    public static final String TT_WA_LINKS_PREFIX = "tikphone:tt:wlinks:";
    public static final String TT_WA_COUNTER_PREFIX = "tikphone:tt:wcounter:";
    public static final String TT_WA_INTERVAL_PREFIX = "tikphone:tt:winterval:";
    public static final String TT_CLICK_COUNTER_PREFIX = "tikphone:tt:clickcnt:";
    public static final String TT_TOKEN_LOCK_PREFIX = "tikphone:tt:tlock:";

    // ====== Business sequence generator ======
    public static final String SEQ_PREFIX = "tikphone:seq:";

    public void set(String key, String value, long timeout, TimeUnit unit) {
        redisTemplate.opsForValue().set(key, value, timeout, unit);
    }

    public void set(String key, String value, Duration duration) {
        redisTemplate.opsForValue().set(key, value, duration);
    }

    public String get(String key) {
        return redisTemplate.opsForValue().get(key);
    }

    public Boolean delete(String key) {
        return redisTemplate.delete(key);
    }

    public Boolean hasKey(String key) {
        return redisTemplate.hasKey(key);
    }

    public Boolean setIfAbsent(String key, String value, long timeout, TimeUnit unit) {
        return redisTemplate.opsForValue().setIfAbsent(key, value, timeout, unit);
    }

    /**
     * Store JWT session
     */
    public void storeToken(String token, String userId, long timeoutMinutes) {
        set(TOKEN_PREFIX + token, userId, timeoutMinutes, TimeUnit.MINUTES);
    }

    /**
     * Validate and get userId from stored token
     */
    public String getTokenUserId(String token) {
        return get(TOKEN_PREFIX + token);
    }

    /**
     * Remove token (logout)
     */
    public void removeToken(String token) {
        delete(TOKEN_PREFIX + token);
    }

    /**
     * Idempotency check
     */
    public boolean checkIdempotent(String key) {
        return Boolean.TRUE.equals(setIfAbsent(IDEMPOTENT_PREFIX + key, "1", 24, TimeUnit.HOURS));
    }

    /**
     * Atomic increment
     */
    public Long increment(String key) {
        return redisTemplate.opsForValue().increment(key);
    }

    /**
     * Atomic increment with TTL (set expiry only on first creation)
     */
    public Long incrementWithTtl(String key, long timeout, TimeUnit unit) {
        Long result = redisTemplate.opsForValue().increment(key);
        if (result != null && result == 1L) {
            redisTemplate.expire(key, timeout, unit);
        }
        return result;
    }
}
