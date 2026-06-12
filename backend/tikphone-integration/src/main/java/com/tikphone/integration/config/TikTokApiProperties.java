package com.tikphone.integration.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * TikTok Business API configuration properties.
 * No real credentials are stored here - all sensitive values come from database.
 */
@Data
@Component
@ConfigurationProperties(prefix = "tikphone.tiktok")
public class TikTokApiProperties {

    /**
     * TikTok Marketing API base URL
     */
    private String baseUrl = "https://business-api.tiktok.com/open_api/v1.3";

    /**
     * TikTok OAuth authorization portal URL
     */
    private String authUrl = "https://business-api.tiktok.com/portal/auth";

    /**
     * OAuth token exchange endpoint
     */
    private String tokenUrl = "https://business-api.tiktok.com/open_api/v1.3/oauth2/access_token/";

    /**
     * OAuth token refresh endpoint
     */
    private String refreshTokenUrl = "https://business-api.tiktok.com/open_api/v1.3/oauth2/refresh_token/";

    /**
     * OAuth callback path (relative to server domain)
     */
    private String callbackPath = "/api/v1/tiktok/auth/callback";

    /**
     * Hours before token expiry to trigger proactive refresh
     */
    private long tokenRefreshBeforeExpiryHours = 4;

    /**
     * Interval in hours for the token refresh check job
     */
    private long tokenCheckIntervalHours = 20;

    /**
     * Interval in milliseconds for the token refresh check job (used by @Scheduled fixedRateString).
     * Defaults to 72000000ms (20 hours).
     */
    private long tokenCheckIntervalMs = 72000000L;

    /**
     * Default fallback WhatsApp URL when no configured link is available
     */
    private String defaultWhatsappUrl = "https://wa.me/2348000000000";

    /**
     * Server's own public URL (used for building landing page URLs in ad creation).
     * Example: https://tikphone.example.com
     */
    private String serverUrl = "http://localhost:8080";

    /**
     * AES encryption key for app_secret (loaded from environment variable TIKPHONE_AES_KEY)
     */
    private String aesKey;
}
