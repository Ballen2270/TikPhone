-- =====================================================
-- V7: TikTok Business API integration tables
-- =====================================================

-- TikTok OAuth authorization config
CREATE TABLE tiktok_auth_config (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    app_id                  VARCHAR(50) NOT NULL COMMENT 'TikTok App ID (CLIENT_KEY)',
    app_secret              VARCHAR(200) NOT NULL COMMENT 'Encrypted app secret (AES)',
    access_token            VARCHAR(500) DEFAULT NULL COMMENT 'Current Access Token',
    refresh_token           VARCHAR(500) DEFAULT NULL COMMENT 'Current Refresh Token (may rotate)',
    token_type              VARCHAR(50) DEFAULT 'Bearer' COMMENT 'Token type',
    expires_at              DATETIME DEFAULT NULL COMMENT 'Access Token expiry time',
    refresh_expires_at      DATETIME DEFAULT NULL COMMENT 'Refresh Token expiry time',
    redirect_uri            VARCHAR(500) DEFAULT NULL COMMENT 'OAuth callback URL',
    auth_status             TINYINT NOT NULL DEFAULT 0 COMMENT '0=Not authorized, 1=Authorized, 2=Expired, 3=Failed',
    last_auth_time          DATETIME DEFAULT NULL COMMENT 'Last authorization time',
    last_refresh_time       DATETIME DEFAULT NULL COMMENT 'Last token refresh time',
    org_id                  BIGINT DEFAULT NULL COMMENT 'Owner organization',
    remark                  VARCHAR(500) DEFAULT NULL,
    is_deleted              TINYINT NOT NULL DEFAULT 0,
    version                 INT NOT NULL DEFAULT 1,
    create_time             DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time             DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by              BIGINT DEFAULT NULL,
    updated_by              BIGINT DEFAULT NULL,

    UNIQUE KEY uk_app_id (app_id),
    INDEX idx_auth_org (org_id),
    INDEX idx_auth_status (auth_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='TikTok OAuth authorization config';

-- TikTok ad accounts (normalized from OAuth advertiser_ids)
CREATE TABLE tiktok_ad_account (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    auth_config_id          BIGINT NOT NULL COMMENT 'FK tiktok_auth_config',
    advertiser_id           VARCHAR(50) NOT NULL COMMENT 'TikTok advertiser ID',
    advertiser_name         VARCHAR(200) DEFAULT NULL COMMENT 'Advertiser name',
    org_id                  BIGINT DEFAULT NULL COMMENT 'Owner organization',
    status                  TINYINT NOT NULL DEFAULT 1 COMMENT '1=Active, 0=Disabled',
    is_deleted              TINYINT NOT NULL DEFAULT 0,
    version                 INT NOT NULL DEFAULT 1,
    create_time             DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time             DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by              BIGINT DEFAULT NULL,
    updated_by              BIGINT DEFAULT NULL,

    UNIQUE KEY uk_auth_advertiser (auth_config_id, advertiser_id),
    INDEX idx_ad_account_org (org_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='TikTok ad accounts';

-- TikTok video promotion config (short link mapping)
CREATE TABLE tiktok_video_config (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    video_code              VARCHAR(50) NOT NULL COMMENT 'Short link code (UUID-based, unguessable)',
    video_title             VARCHAR(255) DEFAULT NULL COMMENT 'Video title',
    video_url               VARCHAR(500) DEFAULT NULL COMMENT 'TikTok video URL',
    tiktok_video_id         VARCHAR(100) DEFAULT NULL COMMENT 'Marketing API video_id',
    source_account_id       BIGINT DEFAULT NULL COMMENT 'FK source_account',
    source_video_id         BIGINT DEFAULT NULL COMMENT 'FK source_video',
    auth_config_id          BIGINT DEFAULT NULL COMMENT 'FK tiktok_auth_config',
    ad_account_id           BIGINT DEFAULT NULL COMMENT 'FK tiktok_ad_account',
    ad_id                   VARCHAR(100) DEFAULT NULL COMMENT 'TikTok ad ID',
    landing_page_url        VARCHAR(500) DEFAULT NULL COMMENT 'Landing page URL (= /t/{video_code})',
    whatsapp_link_id        BIGINT DEFAULT NULL COMMENT 'Specific WhatsApp link ID (null=round-robin)',
    status                  TINYINT NOT NULL DEFAULT 1 COMMENT '1=Active, 0=Disabled',
    org_id                  BIGINT NOT NULL COMMENT 'Owner organization (tenant isolation for public endpoint)',
    remark                  VARCHAR(500) DEFAULT NULL,
    is_deleted              TINYINT NOT NULL DEFAULT 0,
    version                 INT NOT NULL DEFAULT 1,
    create_time             DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time             DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by              BIGINT DEFAULT NULL,
    updated_by              BIGINT DEFAULT NULL,

    UNIQUE KEY uk_video_code (video_code),
    INDEX idx_video_source_account (source_account_id),
    INDEX idx_video_org_status (org_id, status),
    INDEX idx_video_auth_config (auth_config_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='TikTok video promotion config';

-- TikTok click events (high-write, append-only)
CREATE TABLE tiktok_click_event (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    video_code              VARCHAR(50) NOT NULL COMMENT 'Short link code',
    video_config_id         BIGINT DEFAULT NULL COMMENT 'FK tiktok_video_config',
    org_id                  BIGINT NOT NULL COMMENT 'Tenant ID (inherited from video_config)',
    auth_config_id          BIGINT DEFAULT NULL COMMENT 'FK tiktok_auth_config',
    ad_account_id           BIGINT DEFAULT NULL COMMENT 'FK tiktok_ad_account',
    source_account_id       BIGINT DEFAULT NULL COMMENT 'Source account',
    whatsapp_link_id        BIGINT DEFAULT NULL COMMENT 'WhatsApp link used for redirect',
    ip                      VARCHAR(50) DEFAULT NULL COMMENT 'Client IP',
    user_agent              VARCHAR(500) DEFAULT NULL COMMENT 'Browser UA',
    ttclid                  VARCHAR(200) DEFAULT NULL COMMENT 'TikTok Click ID (attribution)',
    referrer                VARCHAR(500) DEFAULT NULL COMMENT 'Referrer page',
    redirected_to           VARCHAR(500) DEFAULT NULL COMMENT 'Actual WhatsApp URL redirected to',
    click_time              DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Click timestamp',
    country                 VARCHAR(10) DEFAULT NULL COMMENT 'Country code (from IP)',
    is_deleted              TINYINT NOT NULL DEFAULT 0,
    create_time             DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time             DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by              BIGINT DEFAULT NULL,
    updated_by              BIGINT DEFAULT NULL,

    INDEX idx_click_video_code (video_code),
    INDEX idx_click_time (click_time),
    INDEX idx_click_org_time (org_id, click_time),
    INDEX idx_click_account_time (source_account_id, click_time),
    INDEX idx_click_video_time (video_config_id, click_time),
    INDEX idx_click_ttclid (ttclid)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='TikTok click events';

-- WhatsApp customer service redirect links
CREATE TABLE whatsapp_redirect_link (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    link_name               VARCHAR(100) NOT NULL COMMENT 'Link name (e.g. "Sales Agent Wang")',
    whatsapp_url            VARCHAR(500) NOT NULL COMMENT 'Full WhatsApp URL (with pre-filled message)',
    phone_number            VARCHAR(30) DEFAULT NULL COMMENT 'Associated phone number',
    weight                  INT NOT NULL DEFAULT 1 COMMENT 'Weight for weighted round-robin',
    status                  TINYINT NOT NULL DEFAULT 1 COMMENT '1=Active, 0=Disabled',
    org_id                  BIGINT NOT NULL COMMENT 'Owner organization',
    remark                  VARCHAR(500) DEFAULT NULL,
    is_deleted              TINYINT NOT NULL DEFAULT 0,
    version                 INT NOT NULL DEFAULT 1,
    create_time             DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time             DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by              BIGINT DEFAULT NULL,
    updated_by              BIGINT DEFAULT NULL,

    INDEX idx_whatsapp_org_status (org_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='WhatsApp customer service redirect links';

-- =====================================================
-- Menu seed data for Integration module
-- =====================================================

-- Top-level Integration menu
INSERT INTO sys_menu (menu_name, menu_code, menu_type, parent_id, path, icon, permission, sort_order) VALUES
('Integration', 'integration', 1, 0, '/integration', 'Connection', NULL, 5);

-- Sub-menus under Integration
INSERT INTO sys_menu (menu_name, menu_code, menu_type, parent_id, path, icon, permission, sort_order) VALUES
('TikTok Management', 'integration:tiktok', 2, (SELECT id FROM sys_menu WHERE menu_code='integration' AND is_deleted=0 LIMIT 1), '/integration/tiktok', 'Connection', 'integration:tiktok:view', 1),
('WhatsApp Links', 'integration:whatsapp', 2, (SELECT id FROM sys_menu WHERE menu_code='integration' AND is_deleted=0 LIMIT 1), '/integration/whatsapp-links', 'ChatDotRound', 'integration:whatsapp:view', 2),
('Click Analytics', 'integration:analytics', 2, (SELECT id FROM sys_menu WHERE menu_code='integration' AND is_deleted=0 LIMIT 1), '/integration/analytics', 'DataLine', 'integration:analytics:view', 3);

-- TikTok management button permissions
INSERT INTO sys_menu (menu_name, menu_code, menu_type, parent_id, path, icon, permission, sort_order) VALUES
('TikTok Auth Config', 'integration:tiktok:auth', 3, (SELECT id FROM sys_menu WHERE menu_code='integration:tiktok' AND is_deleted=0 LIMIT 1), NULL, NULL, 'integration:tiktok:auth', 1),
('TikTok Video Config', 'integration:tiktok:video', 3, (SELECT id FROM sys_menu WHERE menu_code='integration:tiktok' AND is_deleted=0 LIMIT 1), NULL, NULL, 'integration:tiktok:video', 2),
('TikTok Upload Video', 'integration:tiktok:upload', 3, (SELECT id FROM sys_menu WHERE menu_code='integration:tiktok' AND is_deleted=0 LIMIT 1), NULL, NULL, 'integration:tiktok:upload', 3),
('TikTok Create Ad', 'integration:tiktok:ad', 3, (SELECT id FROM sys_menu WHERE menu_code='integration:tiktok' AND is_deleted=0 LIMIT 1), NULL, NULL, 'integration:tiktok:ad', 4);

-- WhatsApp link management button permissions
INSERT INTO sys_menu (menu_name, menu_code, menu_type, parent_id, path, icon, permission, sort_order) VALUES
('WhatsApp Add Link', 'integration:whatsapp:add', 3, (SELECT id FROM sys_menu WHERE menu_code='integration:whatsapp' AND is_deleted=0 LIMIT 1), NULL, NULL, 'integration:whatsapp:add', 1),
('WhatsApp Edit Link', 'integration:whatsapp:edit', 3, (SELECT id FROM sys_menu WHERE menu_code='integration:whatsapp' AND is_deleted=0 LIMIT 1), NULL, NULL, 'integration:whatsapp:edit', 2),
('WhatsApp Delete Link', 'integration:whatsapp:delete', 3, (SELECT id FROM sys_menu WHERE menu_code='integration:whatsapp' AND is_deleted=0 LIMIT 1), NULL, NULL, 'integration:whatsapp:delete', 3);

-- Grant Integration permissions to BOSS role (role_id=1)
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT 1, id FROM sys_menu WHERE menu_code LIKE 'integration:%' AND is_deleted = 0;

-- Grant TikTok view + Analytics to STORE_MANAGER role (role_id=2)
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT 2, id FROM sys_menu WHERE menu_code IN ('integration:tiktok', 'integration:tiktok:view', 'integration:analytics', 'integration:analytics:view') AND is_deleted = 0;
