package com.tikphone.integration.tiktok.auth.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.tikphone.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * TikTok OAuth authorization configuration entity.
 * Maps to the tiktok_auth_config table.
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("tiktok_auth_config")
public class TikTokAuthConfig extends BaseEntity {

    /** TikTok App ID (CLIENT_KEY) */
    private String appId;

    /** Encrypted app secret (AES) */
    private String appSecret;

    /** Current Access Token */
    private String accessToken;

    /** Current Refresh Token (may rotate) */
    private String refreshToken;

    /** Token type */
    private String tokenType;

    /** Access Token expiry time */
    private LocalDateTime expiresAt;

    /** Refresh Token expiry time */
    private LocalDateTime refreshExpiresAt;

    /** OAuth callback URL */
    private String redirectUri;

    /**
     * Authorization status:
     * 0 = Not authorized, 1 = Authorized, 2 = Expired, 3 = Failed
     */
    private Integer authStatus;

    /** Last authorization time */
    private LocalDateTime lastAuthTime;

    /** Last token refresh time */
    private LocalDateTime lastRefreshTime;

    /** Owner organization */
    private Long orgId;

    /** Remark */
    private String remark;
}
