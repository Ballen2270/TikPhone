package com.tikphone.integration.analytics.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * TikTok click event entity (append-only, high-write table).
 * Maps to the tiktok_click_event table.
 * <p>
 * NOTE: This table does NOT have a version column, so it cannot extend BaseEntity.
 * The fields are declared explicitly instead.
 */
@Data
@TableName("tiktok_click_event")
public class TikTokClickEvent implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** Short link code */
    private String videoCode;

    /** FK tiktok_video_config */
    private Long videoConfigId;

    /** Tenant ID (inherited from video_config) */
    private Long orgId;

    /** FK tiktok_auth_config */
    private Long authConfigId;

    /** FK tiktok_ad_account */
    private Long adAccountId;

    /** Source account */
    private Long sourceAccountId;

    /** WhatsApp link used for redirect */
    private Long whatsappLinkId;

    /** Client IP */
    private String ip;

    /** Browser user agent */
    private String userAgent;

    /** TikTok Click ID (attribution) */
    private String ttclid;

    /** Referrer page */
    private String referrer;

    /** Actual WhatsApp URL redirected to */
    private String redirectedTo;

    /** Click timestamp */
    private LocalDateTime clickTime;

    /** Country code (from IP) */
    private String country;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableField(fill = FieldFill.INSERT)
    private Long createdBy;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updatedBy;

    @TableLogic
    private Integer isDeleted;
}
