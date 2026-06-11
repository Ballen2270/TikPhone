package com.tikphone.integration.whatsapp.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.tikphone.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * WhatsApp redirect link entity - supports weighted round-robin link selection
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("whatsapp_redirect_link")
public class WhatsAppRedirectLink extends BaseEntity {

    /** Display name for this link */
    private String linkName;

    /** Full WhatsApp URL (e.g. https://wa.me/2348000000000) */
    private String whatsappUrl;

    /** Phone number extracted from the URL */
    private String phoneNumber;

    /** Weight for round-robin selection (default 1) */
    private Integer weight;

    /** Status: 1 = active, 0 = disabled */
    private Integer status;

    /** Organization ID for multi-tenant isolation */
    private Long orgId;

    /** Remark / description */
    private String remark;
}
