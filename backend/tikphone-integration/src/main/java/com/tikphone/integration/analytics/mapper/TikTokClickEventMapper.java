package com.tikphone.integration.analytics.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tikphone.integration.analytics.entity.TikTokClickEvent;
import com.tikphone.integration.analytics.vo.ClickStatsVO;
import com.tikphone.integration.analytics.vo.ClickTrendVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * TikTok click event mapper with custom aggregation queries.
 */
@Mapper
public interface TikTokClickEventMapper extends BaseMapper<TikTokClickEvent> {

    /**
     * Aggregate stats grouped by video code
     */
    List<ClickStatsVO> statsByVideo(@Param("startDate") LocalDateTime startDate,
                                    @Param("endDate") LocalDateTime endDate,
                                    @Param("orgId") Long orgId);

    /**
     * Daily click trend
     */
    List<ClickTrendVO> statsByDate(@Param("startDate") LocalDateTime startDate,
                                   @Param("endDate") LocalDateTime endDate,
                                   @Param("orgId") Long orgId,
                                   @Param("videoConfigId") Long videoConfigId);

    /**
     * Stats grouped by source account
     */
    List<ClickStatsVO> statsBySource(@Param("startDate") LocalDateTime startDate,
                                     @Param("endDate") LocalDateTime endDate,
                                     @Param("orgId") Long orgId);

    /**
     * Summary totals across all videos
     */
    ClickStatsVO summaryStats(@Param("startDate") LocalDateTime startDate,
                              @Param("endDate") LocalDateTime endDate,
                              @Param("orgId") Long orgId);
}
