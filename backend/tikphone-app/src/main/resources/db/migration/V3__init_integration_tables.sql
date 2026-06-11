-- =====================================================
-- V3: Integration tables (conversations, messages, source tracking)
-- =====================================================

-- Channel conversations
CREATE TABLE channel_conversation (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id             BIGINT DEFAULT NULL COMMENT 'FK to customer (may be null for new contacts)',
    platform                VARCHAR(20) NOT NULL COMMENT 'WHATSAPP/TIKTOK',
    external_contact_id     VARCHAR(100) DEFAULT NULL COMMENT 'Platform-specific contact ID',
    owner_user_id           BIGINT DEFAULT NULL COMMENT 'Assigned sales user',
    last_message_time       DATETIME DEFAULT NULL,
    status                  TINYINT NOT NULL DEFAULT 1 COMMENT '1=Active, 0=Closed',
    is_deleted              TINYINT NOT NULL DEFAULT 0,
    create_time             DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time             DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    INDEX idx_conversation_customer (customer_id, platform),
    INDEX idx_conversation_owner (owner_user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Channel conversations';

-- Channel messages
CREATE TABLE channel_message (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    conversation_id         BIGINT NOT NULL,
    direction               TINYINT NOT NULL COMMENT '1=IN, 2=OUT',
    content                 TEXT DEFAULT NULL,
    content_type             VARCHAR(20) DEFAULT 'TEXT' COMMENT 'TEXT/IMAGE/VIDEO/DOCUMENT',
    external_message_id     VARCHAR(100) DEFAULT NULL,
    sent_at                 DATETIME DEFAULT NULL,
    is_deleted              TINYINT NOT NULL DEFAULT 0,
    create_time             DATETIME DEFAULT CURRENT_TIMESTAMP,

    INDEX idx_message_conversation (conversation_id, sent_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Channel messages';

-- Source accounts (TikTok/WhatsApp accounts)
CREATE TABLE source_account (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    platform                VARCHAR(20) NOT NULL COMMENT 'tiktok/whatsapp',
    account_name            VARCHAR(100) NOT NULL,
    account_id              VARCHAR(100) DEFAULT NULL COMMENT 'Platform ID',
    follower_count          BIGINT DEFAULT 0,
    status                  TINYINT NOT NULL DEFAULT 1,
    is_deleted              TINYINT NOT NULL DEFAULT 0,
    create_time             DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time             DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    INDEX idx_source_platform (platform, account_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Source accounts';

-- Source videos
CREATE TABLE source_video (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    account_id              BIGINT DEFAULT NULL COMMENT 'FK to source_account',
    video_url               VARCHAR(500) DEFAULT NULL,
    video_code              VARCHAR(100) DEFAULT NULL,
    title                   VARCHAR(255) DEFAULT NULL,
    view_count              BIGINT DEFAULT 0,
    like_count              BIGINT DEFAULT 0,
    is_deleted              TINYINT NOT NULL DEFAULT 0,
    create_time             DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time             DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    INDEX idx_video_account (account_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Source videos';
