package com.tikphone.integration.whatsapp.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tikphone.common.exception.BizException;
import com.tikphone.common.result.ErrorCode;
import com.tikphone.common.utils.RedisUtil;
import com.tikphone.integration.whatsapp.entity.WhatsAppRedirectLink;
import com.tikphone.integration.whatsapp.mapper.WhatsAppRedirectLinkMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * WhatsApp link management service - CRUD and weighted round-robin selection
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WhatsAppLinkService extends ServiceImpl<WhatsAppRedirectLinkMapper, WhatsAppRedirectLink> {

    private final RedisUtil redisUtil;
    private final ObjectMapper objectMapper;

    private static final long LINKS_CACHE_TTL_MINUTES = 10;

    // ============================================================
    // CRUD operations
    // ============================================================

    /**
     * Create a new WhatsApp redirect link
     */
    @Transactional
    public WhatsAppRedirectLink createLink(WhatsAppRedirectLink link) {
        // Check URL uniqueness within the same org
        long count = this.count(new LambdaQueryWrapper<WhatsAppRedirectLink>()
                .eq(WhatsAppRedirectLink::getWhatsappUrl, link.getWhatsappUrl())
                .eq(WhatsAppRedirectLink::getOrgId, link.getOrgId())
                .eq(WhatsAppRedirectLink::getIsDeleted, 0));
        if (count > 0) {
            throw new BizException(ErrorCode.WHATSAPP_LINK_URL_EXISTS);
        }

        if (link.getWeight() == null) {
            link.setWeight(1);
        }
        if (link.getStatus() == null) {
            link.setStatus(1);
        }

        this.save(link);
        refreshCache(link.getOrgId());
        log.info("Created WhatsApp link [{}] for org [{}]", link.getId(), link.getOrgId());
        return link;
    }

    /**
     * Update an existing WhatsApp redirect link (optimistic lock via BaseEntity.version)
     */
    @Transactional
    public WhatsAppRedirectLink updateLink(Long id, WhatsAppRedirectLink link) {
        WhatsAppRedirectLink existing = getByIdAndCheck(id);
        link.setId(id);
        link.setOrgId(existing.getOrgId());

        // If URL is being changed, check uniqueness
        if (link.getWhatsappUrl() != null
                && !link.getWhatsappUrl().equals(existing.getWhatsappUrl())) {
            long count = this.count(new LambdaQueryWrapper<WhatsAppRedirectLink>()
                    .eq(WhatsAppRedirectLink::getWhatsappUrl, link.getWhatsappUrl())
                    .eq(WhatsAppRedirectLink::getOrgId, existing.getOrgId())
                    .eq(WhatsAppRedirectLink::getIsDeleted, 0)
                    .ne(WhatsAppRedirectLink::getId, id));
            if (count > 0) {
                throw new BizException(ErrorCode.WHATSAPP_LINK_URL_EXISTS);
            }
        }

        this.updateById(link);
        refreshCache(existing.getOrgId());
        log.info("Updated WhatsApp link [{}] for org [{}]", id, existing.getOrgId());
        return link;
    }

    /**
     * Logical delete a WhatsApp redirect link
     */
    @Transactional
    public void deleteLink(Long id) {
        WhatsAppRedirectLink existing = getByIdAndCheck(id);
        this.removeById(id);
        refreshCache(existing.getOrgId());
        log.info("Deleted WhatsApp link [{}] for org [{}]", id, existing.getOrgId());
    }

    /**
     * Toggle link status between active (1) and disabled (0)
     */
    @Transactional
    public WhatsAppRedirectLink toggleStatus(Long id) {
        WhatsAppRedirectLink link = getByIdAndCheck(id);
        link.setStatus(link.getStatus() == 1 ? 0 : 1);
        this.updateById(link);
        refreshCache(link.getOrgId());
        log.info("Toggled WhatsApp link [{}] status to [{}] for org [{}]",
                id, link.getStatus(), link.getOrgId());
        return link;
    }

    /**
     * List all links for a given organization
     */
    public List<WhatsAppRedirectLink> listLinks(Long orgId) {
        return this.list(new LambdaQueryWrapper<WhatsAppRedirectLink>()
                .eq(WhatsAppRedirectLink::getOrgId, orgId)
                .eq(WhatsAppRedirectLink::getIsDeleted, 0)
                .orderByDesc(WhatsAppRedirectLink::getUpdateTime));
    }

    // ============================================================
    // Weighted round-robin selection
    // ============================================================

    /**
     * Select a WhatsApp link using weighted round-robin.
     * <p>
     * Algorithm:
     * 1. Load active links from Redis cache (or DB on cache miss).
     * 2. Atomically increment a counter via Redis INCR.
     * 3. Build weight intervals from the cached link list.
     * 4. Select the link whose interval contains (counter % totalWeight).
     */
    public WhatsAppRedirectLink selectLink(Long orgId) {
        List<WhatsAppRedirectLink> activeLinks = getActiveLinksFromCache(orgId);

        if (activeLinks.isEmpty()) {
            throw new BizException(ErrorCode.WHATSAPP_NO_AVAILABLE_LINK);
        }

        // Atomic counter increment
        String counterKey = RedisUtil.TT_WA_COUNTER_PREFIX + orgId;
        long counter = redisUtil.increment(counterKey);

        // Build weight intervals and select
        int totalWeight = 0;
        for (WhatsAppRedirectLink link : activeLinks) {
            totalWeight += link.getWeight();
        }

        long index = counter % totalWeight;
        int cumulative = 0;
        for (WhatsAppRedirectLink link : activeLinks) {
            cumulative += link.getWeight();
            if (index < cumulative) {
                log.debug("Selected WhatsApp link [{}] (counter={}, index={}, totalWeight={})",
                        link.getId(), counter, index, totalWeight);
                return link;
            }
        }

        // Fallback - should not reach here
        return activeLinks.get(activeLinks.size() - 1);
    }

    // ============================================================
    // Cache management
    // ============================================================

    /**
     * Invalidate the Redis cache for a given organization.
     * Called after every create/update/delete/toggle operation.
     */
    public void refreshCache(Long orgId) {
        String linksKey = RedisUtil.TT_WA_LINKS_PREFIX + orgId;
        redisUtil.delete(linksKey);
        log.debug("Refreshed WhatsApp link cache for org [{}]", orgId);
    }

    // ============================================================
    // Internal helpers
    // ============================================================

    /**
     * Get active links from Redis cache. On cache miss, load from DB and cache for 10 minutes.
     */
    private List<WhatsAppRedirectLink> getActiveLinksFromCache(Long orgId) {
        String linksKey = RedisUtil.TT_WA_LINKS_PREFIX + orgId;

        try {
            String cached = redisUtil.get(linksKey);
            if (cached != null) {
                return objectMapper.readValue(cached, new TypeReference<List<WhatsAppRedirectLink>>() {});
            }
        } catch (JsonProcessingException e) {
            log.warn("Failed to deserialize cached WhatsApp links for org [{}], reloading from DB", orgId, e);
        }

        // Cache miss - load from DB
        List<WhatsAppRedirectLink> activeLinks = this.list(new LambdaQueryWrapper<WhatsAppRedirectLink>()
                .eq(WhatsAppRedirectLink::getOrgId, orgId)
                .eq(WhatsAppRedirectLink::getStatus, 1)
                .eq(WhatsAppRedirectLink::getIsDeleted, 0));

        // Cache the result
        try {
            String json = objectMapper.writeValueAsString(activeLinks);
            redisUtil.set(linksKey, json, LINKS_CACHE_TTL_MINUTES, TimeUnit.MINUTES);
        } catch (JsonProcessingException e) {
            log.warn("Failed to cache WhatsApp links for org [{}]", orgId, e);
        }

        return activeLinks;
    }

    /**
     * Get a link by ID and verify it exists
     */
    private WhatsAppRedirectLink getByIdAndCheck(Long id) {
        WhatsAppRedirectLink link = this.getById(id);
        if (link == null || link.getIsDeleted() == 1) {
            throw new BizException(ErrorCode.WHATSAPP_LINK_NOT_FOUND);
        }
        return link;
    }
}
