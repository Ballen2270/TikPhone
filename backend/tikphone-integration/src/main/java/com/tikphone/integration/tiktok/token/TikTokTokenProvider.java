package com.tikphone.integration.tiktok.token;

import cn.hutool.crypto.SecureUtil;
import cn.hutool.crypto.symmetric.AES;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tikphone.common.exception.BizException;
import com.tikphone.common.result.ErrorCode;
import com.tikphone.common.utils.RedisUtil;
import com.tikphone.integration.config.TikTokApiProperties;
import com.tikphone.integration.tiktok.auth.entity.TikTokAuthConfig;
import com.tikphone.integration.tiktok.auth.mapper.TikTokAuthConfigMapper;
import com.tikphone.integration.tiktok.client.TikTokApiException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * TikTok token management: retrieval, caching, and refresh.
 *
 * Token retrieval strategy:
 * 1. Check Redis cache first (TT_TOKEN_PREFIX + configId)
 * 2. Fallback to database, cache to Redis with calculated TTL
 * 3. If expired, trigger refresh
 *
 * Token refresh uses Redis distributed lock (SETNX) to prevent concurrent refresh storms.
 * TikTok may rotate refresh_token, so access_token and refresh_token are updated atomically
 * with optimistic locking via the version field.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TikTokTokenProvider {

    private final RedisUtil redisUtil;
    private final TikTokAuthConfigMapper authConfigMapper;
    private final TikTokApiProperties properties;
    private final WebClient tikTokWebClient;
    private final ObjectMapper objectMapper;

    private static final long LOCK_TTL_SECONDS = 30;
    private static final long LOCK_WAIT_MILLIS = 100;
    private static final long TOKEN_EXPIRY_BUFFER_SECONDS = 300;

    /**
     * Get a valid access token for the given config.
     * Returns from Redis cache if available, falls back to database,
     * and throws if the token is expired and cannot be refreshed.
     *
     * @param configId the auth config ID
     * @return a valid access token string
     */
    public String getAccessToken(Long configId) {
        // 1. Try Redis cache
        String cacheKey = RedisUtil.TT_TOKEN_PREFIX + configId;
        String cachedToken = redisUtil.get(cacheKey);
        if (cachedToken != null) {
            return cachedToken;
        }

        // 2. Fallback to database
        TikTokAuthConfig config = authConfigMapper.selectById(configId);
        if (config == null) {
            throw new BizException(ErrorCode.TIKTOK_AUTH_CONFIG_NOT_FOUND);
        }

        String accessToken = config.getAccessToken();
        LocalDateTime expiresAt = config.getExpiresAt();

        // 3. Check if token is present and not expired
        if (accessToken == null || accessToken.isBlank()) {
            throw new BizException(ErrorCode.TIKTOK_AUTH_NOT_AUTHORIZED);
        }

        if (expiresAt != null && LocalDateTime.now().isAfter(expiresAt)) {
            // Token is expired, try refreshing
            return refreshToken(configId);
        }

        // 4. Cache to Redis with TTL = expires_at - now - buffer
        long ttlSeconds = calculateTtlSeconds(expiresAt);
        if (ttlSeconds > 0) {
            redisUtil.set(cacheKey, accessToken, ttlSeconds, TimeUnit.SECONDS);
        }

        return accessToken;
    }

    /**
     * Refresh the access token using TikTok's refresh_token endpoint.
     * Uses Redis SETNX distributed lock to ensure only one thread performs the refresh.
     *
     * @param configId the auth config ID
     * @return the new access token
     */
    public String refreshToken(Long configId) {
        String lockKey = RedisUtil.TT_TOKEN_LOCK_PREFIX + configId;
        String lockValue = Thread.currentThread().threadId() + "-" + System.currentTimeMillis();

        // Try to acquire distributed lock
        Boolean gotLock = redisUtil.setIfAbsent(lockKey, lockValue, LOCK_TTL_SECONDS, TimeUnit.SECONDS);

        if (Boolean.TRUE.equals(gotLock)) {
            try {
                return doRefreshToken(configId);
            } finally {
                // Always release lock
                redisUtil.delete(lockKey);
            }
        } else {
            // Another thread is refreshing; wait and re-read from Redis
            log.info("Token refresh lock contention for configId={}, waiting for refresh by another thread", configId);
            try {
                Thread.sleep(LOCK_WAIT_MILLIS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new BizException(ErrorCode.TIKTOK_TOKEN_REFRESH_FAILED);
            }

            String cacheKey = RedisUtil.TT_TOKEN_PREFIX + configId;
            String cachedToken = redisUtil.get(cacheKey);
            if (cachedToken != null) {
                return cachedToken;
            }

            // Still no token after wait, retry DB
            TikTokAuthConfig config = authConfigMapper.selectById(configId);
            if (config != null && config.getAccessToken() != null) {
                return config.getAccessToken();
            }

            throw new BizException(ErrorCode.TIKTOK_TOKEN_REFRESH_FAILED);
        }
    }

    /**
     * Called by TikTokApiClient when it receives a 401 response.
     * Delegates to refreshToken.
     *
     * @param configId the auth config ID
     * @return the new access token after refresh
     */
    public String onTokenExpired(Long configId) {
        log.info("Token expired notification for configId={}, triggering refresh", configId);
        return refreshToken(configId);
    }

    /**
     * Execute the actual token refresh: call TikTok API, update DB (optimistic lock), cache to Redis.
     */
    private String doRefreshToken(Long configId) {
        TikTokAuthConfig config = authConfigMapper.selectById(configId);
        if (config == null) {
            throw new BizException(ErrorCode.TIKTOK_AUTH_CONFIG_NOT_FOUND);
        }

        if (config.getRefreshToken() == null || config.getRefreshToken().isBlank()) {
            throw new BizException(ErrorCode.TIKTOK_AUTH_NOT_AUTHORIZED);
        }

        // Decrypt app_secret
        String decryptedSecret = decryptSecret(config.getAppSecret());

        // Build refresh token request body
        Map<String, String> requestBody = Map.of(
                "app_id", config.getAppId(),
                "secret", decryptedSecret,
                "refresh_token", config.getRefreshToken()
        );

        // Call TikTok refresh_token API
        String responseBody;
        try {
            responseBody = tikTokWebClient.post()
                    .uri(properties.getRefreshTokenUrl())
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();
        } catch (Exception e) {
            log.error("TikTok token refresh API call failed for configId={}: {}", configId, e.getMessage(), e);
            throw new TikTokApiException("Token refresh API call failed: " + e.getMessage());
        }

        // Parse response
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            int code = root.path("code").asInt(-1);

            if (code != 0) {
                String message = root.path("message").asText("Unknown error");
                log.error("TikTok token refresh failed for configId={}, code={}, message={}",
                        configId, code, message);
                throw new TikTokApiException(code, 200, message);
            }

            JsonNode dataNode = root.path("data");
            String newAccessToken = dataNode.path("access_token").asText();
            String newRefreshToken = dataNode.path("refresh_token").asText();
            int expiresIn = dataNode.path("expires_in").asInt();
            int refreshExpiresIn = dataNode.path("refresh_expires_in").asInt();
            String tokenType = dataNode.path("token_type").asText("Bearer");

            // Atomically update DB with optimistic lock
            TikTokAuthConfig updateConfig = new TikTokAuthConfig();
            updateConfig.setId(configId);
            updateConfig.setVersion(config.getVersion()); // Optimistic lock
            updateConfig.setAccessToken(newAccessToken);
            updateConfig.setRefreshToken(newRefreshToken);
            updateConfig.setTokenType(tokenType);
            updateConfig.setExpiresAt(LocalDateTime.now().plusSeconds(expiresIn));
            updateConfig.setRefreshExpiresAt(LocalDateTime.now().plusSeconds(refreshExpiresIn));
            updateConfig.setAuthStatus(1); // AUTHORIZED
            updateConfig.setLastRefreshTime(LocalDateTime.now());

            int rows = authConfigMapper.updateById(updateConfig);
            if (rows == 0) {
                // Optimistic lock conflict - another thread updated
                log.warn("Optimistic lock conflict during token refresh for configId={}, re-reading", configId);
                TikTokAuthConfig reloaded = authConfigMapper.selectById(configId);
                if (reloaded != null && reloaded.getAccessToken() != null) {
                    // Cache the other thread's result
                    cacheToken(configId, reloaded.getAccessToken(), reloaded.getExpiresAt());
                    return reloaded.getAccessToken();
                }
                throw new BizException(ErrorCode.TIKTOK_TOKEN_REFRESH_FAILED);
            }

            // Cache new access token to Redis
            cacheToken(configId, newAccessToken, updateConfig.getExpiresAt());

            log.info("TikTok token refreshed successfully for configId={}, new expiresAt={}",
                    configId, updateConfig.getExpiresAt());
            return newAccessToken;

        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to parse TikTok token refresh response for configId={}: {}", configId, e.getMessage(), e);
            throw new TikTokApiException("Failed to parse token refresh response");
        }
    }

    /**
     * Cache the access token to Redis with appropriate TTL.
     */
    private void cacheToken(Long configId, String accessToken, LocalDateTime expiresAt) {
        String cacheKey = RedisUtil.TT_TOKEN_PREFIX + configId;
        long ttlSeconds = calculateTtlSeconds(expiresAt);
        if (ttlSeconds > 0) {
            redisUtil.set(cacheKey, accessToken, ttlSeconds, TimeUnit.SECONDS);
        } else {
            // Token already expired or about to expire, short TTL as safety net
            redisUtil.set(cacheKey, accessToken, 60, TimeUnit.SECONDS);
        }
    }

    /**
     * Calculate Redis TTL in seconds: expires_at - now - buffer.
     * Returns 0 if the result would be negative.
     */
    private long calculateTtlSeconds(LocalDateTime expiresAt) {
        if (expiresAt == null) {
            return 0;
        }
        long seconds = ChronoUnit.SECONDS.between(LocalDateTime.now(), expiresAt) - TOKEN_EXPIRY_BUFFER_SECONDS;
        return Math.max(0, seconds);
    }

    /**
     * Decrypt AES-encrypted app secret.
     */
    private String decryptSecret(String encryptedSecret) {
        try {
            byte[] keyBytes = properties.getAesKey().getBytes();
            AES aes = SecureUtil.aes(keyBytes);
            return aes.decryptStr(encryptedSecret);
        } catch (Exception e) {
            log.error("Failed to decrypt app secret: {}", e.getMessage());
            throw new BizException(ErrorCode.TIKTOK_AUTH_CONFIG_NOT_FOUND);
        }
    }
}
