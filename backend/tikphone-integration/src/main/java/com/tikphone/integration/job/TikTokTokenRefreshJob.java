package com.tikphone.integration.job;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.tikphone.integration.config.TikTokApiProperties;
import com.tikphone.integration.tiktok.auth.entity.TikTokAuthConfig;
import com.tikphone.integration.tiktok.auth.mapper.TikTokAuthConfigMapper;
import com.tikphone.integration.tiktok.token.TikTokTokenProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Scheduled job that proactively refreshes TikTok access tokens
 * before they expire.
 * <p>
 * Runs every 20 hours (configurable via tikphone.tiktok.token-check-interval-hours).
 * Queries all authorized auth configs and refreshes tokens that will expire
 * within the configured buffer window (default 4 hours).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TikTokTokenRefreshJob {

    private final TikTokAuthConfigMapper authConfigMapper;
    private final TikTokTokenProvider tokenProvider;
    private final TikTokApiProperties properties;

    @Scheduled(fixedRateString = "${tikphone.tiktok.token-check-interval-ms:72000000}")
    @SchedulerLock(name = "tiktokTokenRefresh", lockAtMostFor = "10m")
    public void refreshExpiringTokens() {
        log.info("TikTokTokenRefreshJob started");

        // Query all authorized configs that are not deleted
        List<TikTokAuthConfig> configs = authConfigMapper.selectList(
                new LambdaQueryWrapper<TikTokAuthConfig>()
                        .eq(TikTokAuthConfig::getAuthStatus, 1)
                        .eq(TikTokAuthConfig::getIsDeleted, 0)
        );

        if (configs.isEmpty()) {
            log.info("TikTokTokenRefreshJob: no authorized configs found, skipping");
            return;
        }

        LocalDateTime refreshThreshold = LocalDateTime.now()
                .plusHours(properties.getTokenRefreshBeforeExpiryHours());

        int refreshed = 0;
        int skipped = 0;
        int failed = 0;

        for (TikTokAuthConfig config : configs) {
            try {
                // Check if token is about to expire or already expired
                if (config.getExpiresAt() != null
                        && config.getExpiresAt().isBefore(refreshThreshold)) {
                    log.info("Refreshing token for auth config id={}, appId={}, expiresAt={}",
                            config.getId(), config.getAppId(), config.getExpiresAt());
                    tokenProvider.refreshToken(config.getId());
                    refreshed++;
                    log.info("Token refreshed successfully for auth config id={}", config.getId());
                } else {
                    skipped++;
                    log.debug("Token for auth config id={} not yet due for refresh, expiresAt={}",
                            config.getId(), config.getExpiresAt());
                }
            } catch (Exception e) {
                failed++;
                log.error("Failed to refresh token for auth config id={}, appId={}: {}",
                        config.getId(), config.getAppId(), e.getMessage(), e);
                // Continue with next config - one failure must not stop others
            }
        }

        log.info("TikTokTokenRefreshJob completed: total={}, refreshed={}, skipped={}, failed={}",
                configs.size(), refreshed, skipped, failed);
    }
}
