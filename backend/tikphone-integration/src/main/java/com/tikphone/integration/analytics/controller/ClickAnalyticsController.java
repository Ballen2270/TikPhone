package com.tikphone.integration.analytics.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.tikphone.common.base.BaseController;
import com.tikphone.common.result.R;
import com.tikphone.integration.analytics.entity.TikTokClickEvent;
import com.tikphone.integration.analytics.service.ClickAnalyticsService;
import com.tikphone.integration.analytics.vo.ClickStatsVO;
import com.tikphone.integration.analytics.vo.ClickTrendVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Click analytics controller.
 * Provides aggregation endpoints for TikTok click event data.
 * All endpoints are tenant-isolated via getCurrentOrgId().
 */
@Tag(name = "Click Analytics", description = "TikTok click event analytics and reporting")
@RestController
@RequestMapping("/api/v1/analytics/clicks")
@RequiredArgsConstructor
public class ClickAnalyticsController extends BaseController {

    private final ClickAnalyticsService clickAnalyticsService;

    @Operation(summary = "Get click summary totals")
    @GetMapping("/summary")
    @PreAuthorize("hasAuthority('integration:analytics:view')")
    public R<ClickStatsVO> getSummary(
            @Parameter(description = "Start date (yyyy-MM-dd HH:mm:ss)")
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startDate,
            @Parameter(description = "End date (yyyy-MM-dd HH:mm:ss)")
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endDate) {
        Long orgId = getCurrentOrgId();
        return R.ok(clickAnalyticsService.getSummary(orgId, startDate, endDate));
    }

    @Operation(summary = "Get click stats grouped by video")
    @GetMapping("/by-video")
    @PreAuthorize("hasAuthority('integration:analytics:view')")
    public R<List<ClickStatsVO>> getStatsByVideo(
            @Parameter(description = "Start date (yyyy-MM-dd HH:mm:ss)")
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startDate,
            @Parameter(description = "End date (yyyy-MM-dd HH:mm:ss)")
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endDate) {
        Long orgId = getCurrentOrgId();
        return R.ok(clickAnalyticsService.getStatsByVideo(orgId, startDate, endDate));
    }

    @Operation(summary = "Get daily click trend")
    @GetMapping("/by-date")
    @PreAuthorize("hasAuthority('integration:analytics:view')")
    public R<List<ClickTrendVO>> getStatsByDate(
            @Parameter(description = "Start date (yyyy-MM-dd HH:mm:ss)")
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startDate,
            @Parameter(description = "End date (yyyy-MM-dd HH:mm:ss)")
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endDate,
            @Parameter(description = "Video config ID (optional filter)")
            @RequestParam(required = false) Long videoConfigId) {
        Long orgId = getCurrentOrgId();
        return R.ok(clickAnalyticsService.getStatsByDate(orgId, startDate, endDate, videoConfigId));
    }

    @Operation(summary = "Get click stats grouped by source")
    @GetMapping("/by-source")
    @PreAuthorize("hasAuthority('integration:analytics:view')")
    public R<List<ClickStatsVO>> getStatsBySource(
            @Parameter(description = "Start date (yyyy-MM-dd HH:mm:ss)")
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startDate,
            @Parameter(description = "End date (yyyy-MM-dd HH:mm:ss)")
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endDate) {
        Long orgId = getCurrentOrgId();
        return R.ok(clickAnalyticsService.getStatsBySource(orgId, startDate, endDate));
    }

    @Operation(summary = "Get recent click events (paginated)")
    @GetMapping("/recent")
    @PreAuthorize("hasAuthority('integration:analytics:view')")
    public R<IPage<TikTokClickEvent>> getRecentClicks(
            @Parameter(description = "Page number (1-based)")
            @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "Page size")
            @RequestParam(defaultValue = "20") int size) {
        Long orgId = getCurrentOrgId();
        return R.ok(clickAnalyticsService.getRecentClicks(orgId, page, size));
    }
}
