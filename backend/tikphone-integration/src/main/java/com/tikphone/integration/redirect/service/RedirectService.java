package com.tikphone.integration.redirect.service;

import com.tikphone.common.utils.RedisUtil;
import com.tikphone.integration.analytics.entity.TikTokClickEvent;
import com.tikphone.integration.analytics.mapper.TikTokClickEventMapper;
import com.tikphone.integration.config.TikTokApiProperties;
import com.tikphone.integration.tiktok.video.entity.TikTokVideoConfig;
import com.tikphone.integration.tiktok.video.service.TikTokVideoConfigService;
import com.tikphone.integration.whatsapp.entity.WhatsAppRedirectLink;
import com.tikphone.integration.whatsapp.service.WhatsAppLinkService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Core redirect logic for TikTok short links.
 * <p>
 * Flow:
 * 1. Find video config by videoCode (Redis cache -> DB)
 * 2. If not found or disabled, redirect to default WhatsApp URL
 * 3. Select WhatsApp link via weighted round-robin
 * 4. Async record click event (fire-and-forget with sync fallback)
 * 5. Increment Redis click counter
 * 6. Return the WhatsApp URL
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RedirectService {

    private final TikTokVideoConfigService videoConfigService;
    private final WhatsAppLinkService whatsAppLinkService;
    private final TikTokClickEventMapper clickEventMapper;
    private final RedisUtil redisUtil;
    private final TikTokApiProperties properties;

    /**
     * Process a click on a short link and return the WhatsApp URL to redirect to.
     * Click recording is async and will never block the 302 response.
     *
     * @param videoCode the short link code from the URL path
     * @param ip        the client IP address
     * @param userAgent the client User-Agent header
     * @param ttclid    the TikTok Click ID (attribution parameter)
     * @param referrer  the Referer header
     * @return the WhatsApp URL to redirect the user to
     */
    public String processClick(String videoCode, String ip, String userAgent,
                               String ttclid, String referrer) {

        // 1. Find video config (Redis cache -> DB)
        TikTokVideoConfig config = videoConfigService.findByVideoCode(videoCode);

        // 2. If not found or disabled, redirect to default WhatsApp URL
        if (config == null || config.getStatus() != 1) {
            log.info("Video config not found or disabled for code [{}], redirecting to default", videoCode);
            return properties.getDefaultWhatsappUrl();
        }

        // 3. Select WhatsApp link (weighted round-robin)
        String whatsappUrl = properties.getDefaultWhatsappUrl();
        Long whatsappLinkId = null;
        try {
            WhatsAppRedirectLink link = whatsAppLinkService.selectLink(config.getOrgId());
            whatsappUrl = link.getWhatsappUrl();
            whatsappLinkId = link.getId();
        } catch (Exception e) {
            log.warn("No available WhatsApp link for org [{}], using default URL", config.getOrgId(), e);
        }

        // 4. Async record click event (fire-and-forget with fallback)
        final String finalWhatsappUrl = whatsappUrl;
        final Long finalWhatsappLinkId = whatsappLinkId;
        try {
            CompletableFuture.runAsync(() ->
                    recordClick(config, finalWhatsappUrl, finalWhatsappLinkId, ip, userAgent, ttclid, referrer));
        } catch (Exception e) {
            log.error("Failed to async record click, attempting sync fallback", e);
            try {
                recordClick(config, finalWhatsappUrl, finalWhatsappLinkId, ip, userAgent, ttclid, referrer);
            } catch (Exception ex) {
                log.error("Sync click recording also failed for videoCode [{}]", videoCode, ex);
            }
        }

        // 5. Redis INCR click counter (non-critical, best-effort)
        try {
            redisUtil.incrementWithTtl(
                    RedisUtil.TT_CLICK_COUNTER_PREFIX + config.getId(),
                    24, TimeUnit.HOURS);
        } catch (Exception e) {
            log.debug("Redis click counter increment failed for config [{}]", config.getId(), e);
        }

        return whatsappUrl;
    }

    /**
     * Record a click event to the database.
     */
    private void recordClick(TikTokVideoConfig config, String whatsappUrl, Long whatsappLinkId,
                             String ip, String userAgent, String ttclid, String referrer) {
        TikTokClickEvent event = new TikTokClickEvent();
        event.setVideoCode(config.getVideoCode());
        event.setVideoConfigId(config.getId());
        event.setOrgId(config.getOrgId());
        event.setAuthConfigId(config.getAuthConfigId());
        event.setAdAccountId(config.getAdAccountId());
        event.setSourceAccountId(config.getSourceAccountId());
        event.setWhatsappLinkId(whatsappLinkId);
        event.setIp(ip);
        event.setUserAgent(userAgent);
        event.setTtclid(ttclid);
        event.setReferrer(referrer);
        event.setRedirectedTo(whatsappUrl);
        event.setClickTime(LocalDateTime.now());

        clickEventMapper.insert(event);
    }
}
