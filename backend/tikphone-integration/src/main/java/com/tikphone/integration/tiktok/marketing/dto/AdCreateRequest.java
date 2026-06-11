package com.tikphone.integration.tiktok.marketing.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * Request DTO for creating a TikTok ad via the Marketing API.
 */
@Data
public class AdCreateRequest {

    /** TikTok auth config ID for token lookup */
    @NotNull(message = "authConfigId is required")
    private Long authConfigId;

    /** TikTok advertiser (ad account) ID */
    @NotNull(message = "advertiserId is required")
    private Long advertiserId;

    /** TikTok video ID to use in the ad creative */
    @NotNull(message = "videoId is required")
    private String videoId;

    /** Ad text / headline */
    @NotBlank(message = "adText is required")
    private String adText;

    /** Call-to-action type (default: WHATSAPP) */
    private String callToAction = "WHATSAPP";

    /** Display name shown on the ad */
    private String displayName;

    /** Optional: link to an existing TikTokVideoConfig record */
    private Long videoConfigId;

    /** Video name used when auto-creating a TikTokVideoConfig */
    private String videoName;
}
