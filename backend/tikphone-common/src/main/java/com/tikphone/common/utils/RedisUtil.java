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
}
