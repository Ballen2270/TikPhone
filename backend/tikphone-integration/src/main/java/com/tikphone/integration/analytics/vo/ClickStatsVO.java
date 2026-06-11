package com.tikphone.integration.analytics.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Click statistics value object used in aggregation queries.
 */
@Data
public class ClickStatsVO implements Serializable {

    /** Video code (for per-video stats) */
    private String videoCode;

    /** Video config ID (for per-video stats) */
    private Long videoConfigId;

    /** Source account ID (for per-source stats) */
    private Long sourceAccountId;

    /** Total click count */
    private Long clickCount;

    /** Unique IP count */
    private Long uniqueIpCount;

    /** First click timestamp */
    private LocalDateTime firstClick;

    /** Last click timestamp */
    private LocalDateTime lastClick;
}
