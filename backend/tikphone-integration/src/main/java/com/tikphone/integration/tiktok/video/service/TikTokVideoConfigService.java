package com.tikphone.integration.tiktok.video.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tikphone.common.exception.BizException;
import com.tikphone.common.result.ErrorCode;
import com.tikphone.common.utils.RedisUtil;
import com.tikphone.integration.tiktok.video.entity.TikTokVideoConfig;
import com.tikphone.integration.tiktok.video.mapper.TikTokVideoConfigMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * TikTok video config management service.
 * Handles CRUD, Redis caching, and short link code generation.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TikTokVideoConfigService extends ServiceImpl<TikTokVideoConfigMapper, TikTokVideoConfig> {

    private final RedisUtil redisUtil;
    private final ObjectMapper objectMapper;

    private static final long VIDEO_CACHE_TTL_MINUTES = 30;

    // ============================================================
    // CRUD operations
    // ============================================================

    /**
     * Create a new video config.
     * Auto-generates videoCode (first 8 chars of UUID without dashes),
     * checks uniqueness, and builds landingPageUrl.
     */
    @Transactional
    public TikTokVideoConfig create(TikTokVideoConfig config) {
        // Generate unique videoCode
        String videoCode = generateUniqueVideoCode();
        config.setVideoCode(videoCode);
        config.setLandingPageUrl("/t/" + videoCode);

        if (config.getStatus() == null) {
            config.setStatus(1);
        }

        this.save(config);
        cacheConfig(config);
        log.info("Created video config [{}] with code [{}] for org [{}]",
                config.getId(), videoCode, config.getOrgId());
        return config;
    }

    /**
     * Update a video config with optimistic lock.
     */
    @Transactional
    public TikTokVideoConfig update(Long id, TikTokVideoConfig config) {
        TikTokVideoConfig existing = getByIdAndCheck(id);
        config.setId(id);
        config.setVideoCode(existing.getVideoCode());
        config.setOrgId(existing.getOrgId());

        this.updateById(config);

        // Invalidate and re-cache
        invalidateCache(existing.getVideoCode());
        TikTokVideoConfig updated = this.getById(id);
        cacheConfig(updated);

        log.info("Updated video config [{}] (code={})", id, existing.getVideoCode());
        return updated;
    }

    /**
     * Logical delete a video config and clear Redis cache.
     */
    @Transactional
    public void delete(Long id) {
        TikTokVideoConfig existing = getByIdAndCheck(id);
        this.removeById(id);
        invalidateCache(existing.getVideoCode());
        log.info("Deleted video config [{}] (code={})", id, existing.getVideoCode());
    }

    /**
     * Toggle video config status between active (1) and disabled (0).
     */
    @Transactional
    public TikTokVideoConfig toggleStatus(Long id) {
        TikTokVideoConfig config = getByIdAndCheck(id);
        config.setStatus(config.getStatus() == 1 ? 0 : 1);
        this.updateById(config);

        // Invalidate and re-cache with new status
        invalidateCache(config.getVideoCode());
        cacheConfig(config);

        log.info("Toggled video config [{}] status to [{}] (code={})",
                id, config.getStatus(), config.getVideoCode());
        return config;
    }

    /**
     * Find a video config by its videoCode.
     * Checks Redis cache first, falls back to database.
     * Used by the redirect service (public endpoint).
     */
    public TikTokVideoConfig findByVideoCode(String videoCode) {
        // Try cache first
        String cacheKey = RedisUtil.TT_VIDEO_CACHE_PREFIX + videoCode;
        try {
            String cached = redisUtil.get(cacheKey);
            if (cached != null) {
                return objectMapper.readValue(cached, TikTokVideoConfig.class);
            }
        } catch (JsonProcessingException e) {
            log.warn("Failed to deserialize cached video config for code [{}], loading from DB", videoCode, e);
        }

        // Cache miss - load from DB
        TikTokVideoConfig config = this.getOne(new LambdaQueryWrapper<TikTokVideoConfig>()
                .eq(TikTokVideoConfig::getVideoCode, videoCode)
                .eq(TikTokVideoConfig::getIsDeleted, 0));

        if (config != null) {
            cacheConfig(config);
        }

        return config;
    }

    /**
     * List all video configs for a given organization.
     */
    public List<TikTokVideoConfig> listByOrg(Long orgId) {
        return this.list(new LambdaQueryWrapper<TikTokVideoConfig>()
                .eq(TikTokVideoConfig::getOrgId, orgId)
                .eq(TikTokVideoConfig::getIsDeleted, 0)
                .orderByDesc(TikTokVideoConfig::getUpdateTime));
    }

    // ============================================================
    // Cache management
    // ============================================================

    /**
     * Cache a video config to Redis with 30-minute TTL.
     */
    private void cacheConfig(TikTokVideoConfig config) {
        if (config == null || config.getVideoCode() == null) {
            return;
        }
        String cacheKey = RedisUtil.TT_VIDEO_CACHE_PREFIX + config.getVideoCode();
        try {
            String json = objectMapper.writeValueAsString(config);
            redisUtil.set(cacheKey, json, VIDEO_CACHE_TTL_MINUTES, TimeUnit.MINUTES);
        } catch (JsonProcessingException e) {
            log.warn("Failed to cache video config for code [{}]", config.getVideoCode(), e);
        }
    }

    /**
     * Remove a video config from Redis cache.
     */
    private void invalidateCache(String videoCode) {
        if (videoCode == null) {
            return;
        }
        String cacheKey = RedisUtil.TT_VIDEO_CACHE_PREFIX + videoCode;
        redisUtil.delete(cacheKey);
        log.debug("Invalidated video config cache for code [{}]", videoCode);
    }

    // ============================================================
    // Internal helpers
    // ============================================================

    /**
     * Generate a unique videoCode using the first 8 characters of a UUID (without dashes).
     * Retries with a new UUID if a collision is found.
     */
    private String generateUniqueVideoCode() {
        for (int attempt = 0; attempt < 10; attempt++) {
            String code = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
            long count = this.count(new LambdaQueryWrapper<TikTokVideoConfig>()
                    .eq(TikTokVideoConfig::getVideoCode, code)
                    .eq(TikTokVideoConfig::getIsDeleted, 0));
            if (count == 0) {
                return code;
            }
            log.warn("Video code collision on attempt [{}], retrying", attempt + 1);
        }
        throw new BizException(ErrorCode.TIKTOK_VIDEO_CODE_EXISTS);
    }

    /**
     * Get a video config by ID and verify it exists.
     */
    private TikTokVideoConfig getByIdAndCheck(Long id) {
        TikTokVideoConfig config = this.getById(id);
        if (config == null || config.getIsDeleted() == 1) {
            throw new BizException(ErrorCode.TIKTOK_VIDEO_CONFIG_NOT_FOUND);
        }
        return config;
    }
}
