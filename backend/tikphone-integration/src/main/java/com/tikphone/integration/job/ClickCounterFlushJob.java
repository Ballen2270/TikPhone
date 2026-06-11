package com.tikphone.integration.job;

import com.tikphone.common.utils.RedisUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Scheduled job that cleans up stale Redis click counter keys.
 * <p>
 * Since the total_clicks column was removed from tiktok_video_config,
 * this job performs periodic cleanup of old Redis counter keys instead
 * of flushing counters to a database column.
 * <p>
 * Runs every 5 minutes. Scans for keys matching TT_CLICK_COUNTER_PREFIX + "*"
 * and deletes keys that have a remaining TTL of less than 48 hours (i.e. keys
 * that have been alive long enough to be considered stale).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ClickCounterFlushJob {

    private final RedisUtil redisUtil;
    private final StringRedisTemplate redisTemplate;

    /**
     * Minimum TTL (in hours) a key must have to be kept.
     * Keys with TTL less than this threshold are considered stale and cleaned up.
     * Since counter keys are typically created with a short TTL (e.g. 48h),
     * we delete keys whose remaining TTL has dropped below this floor,
     * indicating they are near expiry or have no TTL at all.
     */
    private static final long STALE_TTL_THRESHOLD_HOURS = 0;

    @Scheduled(fixedRate = 5 * 60 * 1000) // every 5 minutes
    @SchedulerLock(name = "clickCounterFlush", lockAtMostFor = "2m")
    public void flushCounters() {
        log.debug("ClickCounterFlushJob started");

        String pattern = RedisUtil.TT_CLICK_COUNTER_PREFIX + "*";
        Set<String> keys = redisTemplate.keys(pattern);

        if (keys == null || keys.isEmpty()) {
            log.debug("ClickCounterFlushJob: no counter keys found");
            return;
        }

        int cleaned = 0;

        for (String key : keys) {
            try {
                Long ttl = redisTemplate.getExpire(key, TimeUnit.HOURS);

                // Delete keys with no TTL (-1) or already expired/negative TTL
                // Keep keys that still have a positive TTL (active counters)
                if (ttl != null && ttl < 0) {
                    // ttl == -1 means no expiry set (stale), ttl == -2 means key does not exist
                    redisUtil.delete(key);
                    cleaned++;
                    log.debug("Cleaned stale counter key: {}", key);
                }
            } catch (Exception e) {
                log.warn("Failed to check/clean counter key {}: {}", key, e.getMessage());
                // Continue with next key
            }
        }

        if (cleaned > 0) {
            log.info("ClickCounterFlushJob completed: scanned={}, cleaned={}", keys.size(), cleaned);
        } else {
            log.debug("ClickCounterFlushJob completed: scanned={}, no stale keys", keys.size());
        }
    }
}
