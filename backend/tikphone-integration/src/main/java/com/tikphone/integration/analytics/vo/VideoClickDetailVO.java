package com.tikphone.integration.analytics.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Video click detail value object.
 * Enriched per-video stats including video metadata.
 */
@Data
public class VideoClickDetailVO implements Serializable {

    /** Video config ID */
    private Long videoConfigId;

    /** Short link code */
    private String videoCode;

    /** Video title */
    private String videoTitle;

    /** Total click count */
    private Long clickCount;

    /** Unique IP count */
    private Long uniqueIpCount;

    /** First click timestamp */
    private LocalDateTime firstClick;

    /** Last click timestamp */
    private LocalDateTime lastClick;
}
