package com.tikphone.integration.tiktok.auth.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.tikphone.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * TikTok ad account entity.
 * Maps to the tiktok_ad_account table.
 * Normalized from OAuth advertiser_ids returned during authorization.
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("tiktok_ad_account")
public class TikTokAdAccount extends BaseEntity {

    /** FK tiktok_auth_config */
    private Long authConfigId;

    /** TikTok advertiser ID */
    private String advertiserId;

    /** Advertiser name */
    private String advertiserName;

    /** Owner organization */
    private Long orgId;

    /**
     * Account status:
     * 1 = Active, 0 = Disabled
     */
    private Integer status;
}
