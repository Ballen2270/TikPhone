package com.tikphone.integration.tiktok.video.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.tikphone.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * TikTok video promotion config entity.
 * Maps to the tiktok_video_config table.
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("tiktok_video_config")
public class TikTokVideoConfig extends BaseEntity {

    /** Short link code (UUID-based, unguessable) */
    private String videoCode;

    /** Video title */
    private String videoTitle;

    /** TikTok video URL */
    private String videoUrl;

    /** Marketing API video_id */
    private String tiktokVideoId;

    /** FK source_account */
    private Long sourceAccountId;

    /** FK source_video */
    private Long sourceVideoId;

    /** FK tiktok_auth_config */
    private Long authConfigId;

    /** FK tiktok_ad_account */
    private Long adAccountId;

    /** TikTok ad ID */
    private String adId;

    /** Landing page URL (= /t/{videoCode}) */
    private String landingPageUrl;

    /** Specific WhatsApp link ID (null = round-robin) */
    private Long whatsappLinkId;

    /** Status: 1 = active, 0 = disabled */
    private Integer status;

    /** Owner organization (tenant isolation for public endpoint) */
    private Long orgId;

    /** Remark */
    private String remark;
}
