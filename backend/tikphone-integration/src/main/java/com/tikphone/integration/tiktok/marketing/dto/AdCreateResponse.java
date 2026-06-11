package com.tikphone.integration.tiktok.marketing.dto;

import lombok.Data;

import java.util.List;

/**
 * Response DTO returned after a successful TikTok ad creation.
 */
@Data
public class AdCreateResponse {

    /** List of created ad IDs */
    private List<String> adIds;

    /** The landing page URL (short link) associated with the ad */
    private String landingPageUrl;
}
