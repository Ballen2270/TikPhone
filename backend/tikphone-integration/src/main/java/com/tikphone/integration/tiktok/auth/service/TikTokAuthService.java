package com.tikphone.integration.tiktok.auth.service;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.SecureUtil;
import cn.hutool.crypto.symmetric.AES;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tikphone.common.exception.BizException;
import com.tikphone.common.result.ErrorCode;
import com.tikphone.common.utils.RedisUtil;
import com.tikphone.integration.config.TikTokApiProperties;
import com.tikphone.integration.tiktok.auth.entity.TikTokAdAccount;
import com.tikphone.integration.tiktok.auth.entity.TikTokAuthConfig;
import com.tikphone.integration.tiktok.auth.mapper.TikTokAdAccountMapper;
import com.tikphone.integration.tiktok.auth.mapper.TikTokAuthConfigMapper;
import com.tikphone.integration.tiktok.client.TikTokApiException;
import com.tikphone.integration.tiktok.token.TikTokTokenProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * TikTok authorization service.
 *
 * Handles OAuth flow, token management, auth config CRUD, and ad account management.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TikTokAuthService extends ServiceImpl<TikTokAuthConfigMapper, TikTokAuthConfig> {

    private final TikTokAdAccountMapper adAccountMapper;
    private final TikTokTokenProvider tokenProvider;
    private final TikTokApiProperties properties;
    private final WebClient tikTokWebClient;
    private final RedisUtil redisUtil;
    private final ObjectMapper objectMapper;

    private static final long STATE_TTL_MINUTES = 10;

    // ==================== OAuth Flow ====================

    /**
     * Generate the TikTok OAuth authorization URL with a random state parameter.
     * The state is stored in Redis for later validation during the callback.
     *
     * @param configId the auth config ID
     * @return the full authorization URL to redirect the user to
     */
    public String generateAuthUrl(Long configId) {
        TikTokAuthConfig config = this.getById(configId);
        if (config == null) {
            throw new BizException(ErrorCode.TIKTOK_AUTH_CONFIG_NOT_FOUND);
        }

        // Generate random state
        String state = IdUtil.fastSimpleUUID();

        // Store state in Redis: value = JSON { configId, orgId }
        JSONObject stateData = new JSONObject();
        stateData.set("configId", configId);
        stateData.set("orgId", config.getOrgId());
        redisUtil.set(RedisUtil.TT_STATE_PREFIX + state, stateData.toString(),
                STATE_TTL_MINUTES, TimeUnit.MINUTES);

        // Build authorization URL
        String redirectUri = config.getRedirectUri();
        if (StrUtil.isBlank(redirectUri)) {
            redirectUri = properties.getCallbackPath();
        }

        return String.format("%s?app_id=%s&state=%s&redirect_uri=%s",
                properties.getAuthUrl(), config.getAppId(), state, redirectUri);
    }

    /**
     * Handle the OAuth callback: validate state, exchange code for tokens,
     * save tokens to DB + Redis, and parse advertiser IDs into ad account rows.
     *
     * @param code  the authorization code from TikTok
     * @param state the state parameter for CSRF validation
     * @return the updated auth config
     */
    @Transactional
    public TikTokAuthConfig handleCallback(String code, String state) {
        // 1. Validate state (exists + one-time use via delete)
        String stateKey = RedisUtil.TT_STATE_PREFIX + state;
        String stateJson = redisUtil.get(stateKey);

        if (stateJson == null) {
            throw new BizException(ErrorCode.TIKTOK_STATE_EXPIRED);
        }

        // Delete state for one-time use
        redisUtil.delete(stateKey);

        // Parse state data
        JSONObject stateData = JSONUtil.parseObj(stateJson);
        Long configId = stateData.getLong("configId");
        if (configId == null) {
            throw new BizException(ErrorCode.TIKTOK_STATE_INVALID);
        }

        // 2. Load auth config
        TikTokAuthConfig config = this.getById(configId);
        if (config == null) {
            throw new BizException(ErrorCode.TIKTOK_AUTH_CONFIG_NOT_FOUND);
        }

        // 3. Exchange code for tokens
        String decryptedSecret = decryptSecret(config.getAppSecret());
        Map<String, String> requestBody = Map.of(
                "app_id", config.getAppId(),
                "secret", decryptedSecret,
                "auth_code", code
        );

        String responseBody;
        try {
            responseBody = tikTokWebClient.post()
                    .uri(properties.getTokenUrl())
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();
        } catch (Exception e) {
            log.error("TikTok token exchange failed for configId={}: {}", configId, e.getMessage(), e);
            throw new BizException(ErrorCode.TIKTOK_AUTH_CALLBACK_FAILED);
        }

        // 4. Parse token response
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            int apiCode = root.path("code").asInt(-1);

            if (apiCode != 0) {
                String message = root.path("message").asText("Unknown error");
                log.error("TikTok token exchange failed: code={}, message={}", apiCode, message);
                throw new BizException(ErrorCode.TIKTOK_AUTH_CALLBACK_FAILED);
            }

            JsonNode dataNode = root.path("data");
            String accessToken = dataNode.path("access_token").asText();
            String refreshToken = dataNode.path("refresh_token").asText();
            int expiresIn = dataNode.path("expires_in").asInt();
            int refreshExpiresIn = dataNode.path("refresh_expires_in").asInt();
            String tokenType = dataNode.path("token_type").asText("Bearer");

            // Parse advertiser_ids
            JsonNode advertiserIdsNode = dataNode.path("advertiser_ids");

            // 5. Update auth config
            config.setAccessToken(accessToken);
            config.setRefreshToken(refreshToken);
            config.setTokenType(tokenType);
            config.setExpiresAt(LocalDateTime.now().plusSeconds(expiresIn));
            config.setRefreshExpiresAt(LocalDateTime.now().plusSeconds(refreshExpiresIn));
            config.setAuthStatus(1); // AUTHORIZED
            config.setLastAuthTime(LocalDateTime.now());
            config.setLastRefreshTime(LocalDateTime.now());
            this.updateById(config);

            // 6. Cache access token to Redis
            String cacheKey = RedisUtil.TT_TOKEN_PREFIX + configId;
            long ttlSeconds = Math.max(1, expiresIn - 300);
            redisUtil.set(cacheKey, accessToken, ttlSeconds, TimeUnit.SECONDS);

            // 7. Save advertiser IDs as ad accounts
            if (advertiserIdsNode != null && advertiserIdsNode.isArray()) {
                saveAdAccounts(configId, config.getOrgId(), advertiserIdsNode);
            }

            log.info("TikTok OAuth callback successful for configId={}, authorized {} advertisers",
                    configId, advertiserIdsNode != null ? advertiserIdsNode.size() : 0);

            return config;

        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to process TikTok callback for configId={}: {}", configId, e.getMessage(), e);
            throw new BizException(ErrorCode.TIKTOK_AUTH_CALLBACK_FAILED);
        }
    }

    // ==================== Auth Config CRUD ====================

    /**
     * Find auth config by ID.
     */
    public TikTokAuthConfig findById(Long id) {
        TikTokAuthConfig config = this.getById(id);
        if (config == null) {
            throw new BizException(ErrorCode.TIKTOK_AUTH_CONFIG_NOT_FOUND);
        }
        return config;
    }

    /**
     * Find all auth configs.
     */
    public List<TikTokAuthConfig> findAll() {
        return this.list(new LambdaQueryWrapper<TikTokAuthConfig>()
                .eq(TikTokAuthConfig::getIsDeleted, 0)
                .orderByDesc(TikTokAuthConfig::getUpdateTime));
    }

    /**
     * Create a new auth config.
     * Encrypts the app_secret before storing.
     */
    @Transactional
    public TikTokAuthConfig create(TikTokAuthConfig config) {
        // Encrypt app_secret
        if (StrUtil.isNotBlank(config.getAppSecret())) {
            config.setAppSecret(encryptSecret(config.getAppSecret()));
        }
        config.setAuthStatus(0); // NOT_AUTHORIZED
        this.save(config);
        return config;
    }

    /**
     * Update an existing auth config.
     * Re-encrypts the app_secret if it has changed.
     */
    @Transactional
    public TikTokAuthConfig update(Long id, TikTokAuthConfig config) {
        TikTokAuthConfig existing = this.getById(id);
        if (existing == null) {
            throw new BizException(ErrorCode.TIKTOK_AUTH_CONFIG_NOT_FOUND);
        }

        config.setId(id);
        config.setVersion(existing.getVersion()); // Optimistic lock

        // Only re-encrypt if the secret has actually changed
        if (StrUtil.isNotBlank(config.getAppSecret()) && !config.getAppSecret().equals(existing.getAppSecret())) {
            config.setAppSecret(encryptSecret(config.getAppSecret()));
        }

        this.updateById(config);
        return config;
    }

    /**
     * Soft-delete an auth config.
     */
    @Transactional
    public void delete(Long id) {
        TikTokAuthConfig config = this.getById(id);
        if (config == null) {
            throw new BizException(ErrorCode.TIKTOK_AUTH_CONFIG_NOT_FOUND);
        }
        config.setIsDeleted(1);
        this.updateById(config);

        // Also clean up Redis cache
        redisUtil.delete(RedisUtil.TT_TOKEN_PREFIX + id);
    }

    /**
     * Manually trigger token refresh for a config.
     */
    public String manualRefresh(Long configId) {
        return tokenProvider.refreshToken(configId);
    }

    /**
     * Get ad accounts for a given auth config.
     */
    public List<TikTokAdAccount> getAdAccounts(Long configId) {
        return adAccountMapper.selectList(new LambdaQueryWrapper<TikTokAdAccount>()
                .eq(TikTokAdAccount::getAuthConfigId, configId)
                .eq(TikTokAdAccount::getIsDeleted, 0)
                .orderByDesc(TikTokAdAccount::getCreateTime));
    }

    // ==================== Private Helpers ====================

    /**
     * Save advertiser IDs from the OAuth response as ad account rows.
     */
    private void saveAdAccounts(Long configId, Long orgId, JsonNode advertiserIdsNode) {
        // Soft-delete existing ad accounts for this config
        List<TikTokAdAccount> existing = adAccountMapper.selectList(
                new LambdaQueryWrapper<TikTokAdAccount>()
                        .eq(TikTokAdAccount::getAuthConfigId, configId)
                        .eq(TikTokAdAccount::getIsDeleted, 0));

        for (TikTokAdAccount account : existing) {
            account.setIsDeleted(1);
            adAccountMapper.updateById(account);
        }

        // Insert new ad accounts
        for (JsonNode advertiserNode : advertiserIdsNode) {
            String advertiserId;
            if (advertiserNode.isTextual()) {
                advertiserId = advertiserNode.asText();
            } else if (advertiserNode.isObject()) {
                advertiserId = advertiserNode.path("advertiser_id").asText();
            } else {
                advertiserId = advertiserNode.asText();
            }

            if (StrUtil.isNotBlank(advertiserId)) {
                TikTokAdAccount account = new TikTokAdAccount();
                account.setAuthConfigId(configId);
                account.setAdvertiserId(advertiserId);
                account.setOrgId(orgId);
                account.setStatus(1); // ACTIVE
                adAccountMapper.insert(account);
            }
        }
    }

    /**
     * Encrypt a plaintext secret using AES.
     */
    private String encryptSecret(String plainSecret) {
        byte[] keyBytes = properties.getAesKey().getBytes();
        AES aes = SecureUtil.aes(keyBytes);
        return aes.encryptHex(plainSecret);
    }

    /**
     * Decrypt an AES-encrypted secret.
     */
    private String decryptSecret(String encryptedSecret) {
        byte[] keyBytes = properties.getAesKey().getBytes();
        AES aes = SecureUtil.aes(keyBytes);
        return aes.decryptStr(encryptedSecret);
    }
}
