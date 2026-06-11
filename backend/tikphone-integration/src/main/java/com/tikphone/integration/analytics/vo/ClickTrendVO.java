package com.tikphone.integration.analytics.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * Daily click trend value object.
 */
@Data
public class ClickTrendVO implements Serializable {

    /** Date of the trend data point */
    private LocalDate clickDate;

    /** Total clicks on this date */
    private Long clickCount;

    /** Unique IPs on this date */
    private Long uniqueIpCount;
}
