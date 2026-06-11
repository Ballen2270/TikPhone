package com.tikphone.integration.analytics.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tikphone.integration.analytics.entity.TikTokClickEvent;
import com.tikphone.integration.analytics.mapper.TikTokClickEventMapper;
import com.tikphone.integration.analytics.vo.ClickStatsVO;
import com.tikphone.integration.analytics.vo.ClickTrendVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Click analytics service.
 * Delegates aggregation queries to TikTokClickEventMapper custom SQL methods.
 * Default date range is last 30 days when not specified.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ClickAnalyticsService {

    private final TikTokClickEventMapper clickEventMapper;

    private static final int DEFAULT_DAYS = 30;

    /**
     * Get summary totals across all videos for the given date range.
     */
    public ClickStatsVO getSummary(Long orgId, LocalDateTime startDate, LocalDateTime endDate) {
        LocalDateTime[] range = resolveDateRange(startDate, endDate);
        return clickEventMapper.summaryStats(range[0], range[1], orgId);
    }

    /**
     * Get click stats grouped by video.
     */
    public List<ClickStatsVO> getStatsByVideo(Long orgId, LocalDateTime startDate, LocalDateTime endDate) {
        LocalDateTime[] range = resolveDateRange(startDate, endDate);
        return clickEventMapper.statsByVideo(range[0], range[1], orgId);
    }

    /**
     * Get daily click trend, optionally filtered by a specific video config.
     */
    public List<ClickTrendVO> getStatsByDate(Long orgId, LocalDateTime startDate,
                                              LocalDateTime endDate, Long videoConfigId) {
        LocalDateTime[] range = resolveDateRange(startDate, endDate);
        return clickEventMapper.statsByDate(range[0], range[1], orgId, videoConfigId);
    }

    /**
     * Get click stats grouped by source account.
     */
    public List<ClickStatsVO> getStatsBySource(Long orgId, LocalDateTime startDate, LocalDateTime endDate) {
        LocalDateTime[] range = resolveDateRange(startDate, endDate);
        return clickEventMapper.statsBySource(range[0], range[1], orgId);
    }

    /**
     * Get a paginated list of recent click events for the org.
     */
    public IPage<TikTokClickEvent> getRecentClicks(Long orgId, int page, int size) {
        Page<TikTokClickEvent> pageReq = new Page<>(page, size);
        return clickEventMapper.selectPage(pageReq,
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<TikTokClickEvent>()
                        .eq(TikTokClickEvent::getOrgId, orgId)
                        .eq(TikTokClickEvent::getIsDeleted, 0)
                        .orderByDesc(TikTokClickEvent::getClickTime));
    }

    /**
     * Resolve date range. If either bound is null, default to last 30 days.
     *
     * @return an array of [startDate, endDate]
     */
    private LocalDateTime[] resolveDateRange(LocalDateTime startDate, LocalDateTime endDate) {
        if (startDate == null || endDate == null) {
            LocalDateTime now = LocalDateTime.now();
            return new LocalDateTime[]{now.minusDays(DEFAULT_DAYS).toLocalDate().atStartOfDay(), now};
        }
        return new LocalDateTime[]{startDate, endDate};
    }
}
