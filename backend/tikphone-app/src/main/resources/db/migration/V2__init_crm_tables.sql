-- =====================================================
-- V2: CRM tables (customer, need, follow-up, quotation, appointment, template)
-- =====================================================

-- Customer (core table)
CREATE TABLE customer (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_no             VARCHAR(20) NOT NULL COMMENT 'Auto-generated ID e.g. CUS-20260610-001',
    customer_name           VARCHAR(100) NOT NULL COMMENT 'Customer name',
    phone                   VARCHAR(20) NOT NULL COMMENT 'WhatsApp number e.g. +2348012345678',
    region                  VARCHAR(100) DEFAULT NULL COMMENT 'e.g. Lagos, Abuja',
    avatar_color            VARCHAR(20) DEFAULT '#409EFF' COMMENT 'Avatar background color',

    -- Source tracking
    source_platform         VARCHAR(50) DEFAULT 'tiktok' COMMENT 'tiktok, whatsapp, referral, walk_in',
    source_account          VARCHAR(100) DEFAULT NULL COMMENT 'TikTok account name',
    source_video            VARCHAR(200) DEFAULT NULL COMMENT 'TikTok video link/ID',

    -- Assignment
    assigned_user_id        BIGINT DEFAULT NULL COMMENT 'FK to sys_user (current sales)',
    assigned_time           DATETIME DEFAULT NULL COMMENT 'When last assigned',
    org_id                  BIGINT DEFAULT NULL COMMENT 'FK to sys_org (store)',

    -- Status & Level
    customer_status         TINYINT NOT NULL DEFAULT 1 COMMENT '1=新客户,2=已联系,3=需求确认,4=已报价,5=分期审核中,6=预约到店,7=已到店,8=已成交,9=未成交,10=失联',
    customer_level          CHAR(1) NOT NULL DEFAULT 'C' COMMENT 'S/A/B/C/D/X(X=Blacklist)',

    -- Timestamps
    first_contact_time      DATETIME DEFAULT NULL COMMENT 'Auto-set on creation',
    last_contact_time       DATETIME DEFAULT NULL COMMENT 'Updated on each follow-up',
    last_follow_up_id       BIGINT DEFAULT NULL COMMENT 'FK to latest follow_up_record',

    -- Auto follow-up tracking
    next_follow_up_time     DATETIME DEFAULT NULL COMMENT 'Scheduled next follow-up',
    reminder_level          TINYINT NOT NULL DEFAULT 0 COMMENT '0=none, 1=24h, 2=72h, 3=7d, 4=15d',
    last_reminder_time      DATETIME DEFAULT NULL,

    -- Customer pool
    is_in_pool              TINYINT NOT NULL DEFAULT 0 COMMENT '1=in public pool (unassigned)',
    pool_enter_time         DATETIME DEFAULT NULL,
    reclaim_count           INT NOT NULL DEFAULT 0,

    remark                  TEXT DEFAULT NULL,
    is_deleted              TINYINT NOT NULL DEFAULT 0,
    version                 INT NOT NULL DEFAULT 1,
    create_time             DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time             DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by              BIGINT DEFAULT NULL,
    updated_by              BIGINT DEFAULT NULL,

    UNIQUE KEY uk_customer_no (customer_no),
    INDEX idx_customer_phone (phone),
    INDEX idx_customer_org_status (org_id, customer_status),
    INDEX idx_customer_org_assigned (org_id, assigned_user_id),
    INDEX idx_customer_org_level (org_id, customer_level, is_in_pool),
    INDEX idx_customer_source (source_platform, source_account),
    INDEX idx_customer_follow_up (next_follow_up_time, reminder_level)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Customer master table';

-- Customer purchase needs (1:1 with customer)
CREATE TABLE customer_need (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id             BIGINT NOT NULL COMMENT 'FK to customer',
    intended_model          VARCHAR(100) DEFAULT NULL COMMENT 'e.g. iPhone 15 Pro',
    intended_brand          VARCHAR(50) DEFAULT NULL COMMENT 'e.g. Apple',
    color                   VARCHAR(50) DEFAULT NULL,
    storage                 VARCHAR(20) DEFAULT NULL COMMENT 'e.g. 256GB',
    budget_min              DECIMAL(14,2) DEFAULT NULL COMMENT 'Min budget in NGN',
    budget_max              DECIMAL(14,2) DEFAULT NULL COMMENT 'Max budget in NGN',
    payment_type            TINYINT DEFAULT 1 COMMENT '1=Full, 2=Installment',
    down_payment            DECIMAL(14,2) DEFAULT NULL,
    installment_terms       INT DEFAULT NULL COMMENT 'Months: 3, 6, 12',
    has_trade_in            TINYINT NOT NULL DEFAULT 0,
    trade_in_model          VARCHAR(100) DEFAULT NULL,
    trade_in_value          DECIMAL(14,2) DEFAULT NULL,
    create_time             DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time             DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    UNIQUE KEY uk_customer_id (customer_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Customer purchase needs';

-- Customer assignment/reclaim log
CREATE TABLE customer_assignment_log (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id             BIGINT NOT NULL,
    from_user_id            BIGINT DEFAULT NULL COMMENT 'Previous sales',
    to_user_id              BIGINT DEFAULT NULL COMMENT 'New sales',
    reason                  VARCHAR(50) NOT NULL COMMENT 'ASSIGN/RECLAIM/RESIGN/TRANSFER',
    assigned_at             DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_assignment_customer (customer_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Customer assignment/reclaim log';

-- Follow-up records
CREATE TABLE follow_up_record (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id             BIGINT NOT NULL,
    follow_up_type          TINYINT NOT NULL COMMENT '1=Phone, 2=WhatsApp, 3=Store visit, 4=Home visit',
    content                 TEXT NOT NULL COMMENT 'Discussion content',
    customer_feedback       TEXT DEFAULT NULL COMMENT 'Customer response/attitude',
    executor_id             BIGINT NOT NULL COMMENT 'Who followed up',
    follow_up_time          DATETIME NOT NULL COMMENT 'When this follow-up happened',
    next_follow_up_time     DATETIME DEFAULT NULL COMMENT 'Scheduled next follow-up',
    is_deleted              TINYINT NOT NULL DEFAULT 0,
    version                 INT NOT NULL DEFAULT 1,
    create_time             DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time             DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by              BIGINT DEFAULT NULL,
    updated_by              BIGINT DEFAULT NULL,

    INDEX idx_followup_customer (customer_id, create_time),
    INDEX idx_followup_executor (executor_id, follow_up_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Follow-up records';

-- Follow-up reminders (persistent)
CREATE TABLE follow_up_reminder (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id             BIGINT NOT NULL,
    reminder_type           VARCHAR(10) NOT NULL COMMENT '24H/72H/7D/15D',
    level                   TINYINT NOT NULL COMMENT '1=24h, 2=72h, 3=7d, 4=15d',
    due_time                DATETIME NOT NULL,
    status                  TINYINT NOT NULL DEFAULT 1 COMMENT '1=PENDING, 2=HANDLED, 3=EXPIRED',
    handled_at              DATETIME DEFAULT NULL,
    create_time             DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time             DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    INDEX idx_reminder_status (status, due_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Follow-up reminders';

-- Quotations
CREATE TABLE quotation (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    quotation_no            VARCHAR(20) NOT NULL COMMENT 'e.g. QT-20260608-001',
    customer_id             BIGINT NOT NULL,
    phone_stock_id          BIGINT DEFAULT NULL COMMENT 'FK to phone_stock',
    model_name              VARCHAR(100) NOT NULL COMMENT 'e.g. iPhone 15 Pro 256GB',
    quoted_price            DECIMAL(14,2) NOT NULL COMMENT 'Price in NGN',
    payment_type            TINYINT DEFAULT 1 COMMENT '1=Full, 2=Installment',
    valid_until             DATETIME NOT NULL COMMENT 'Expiry date',
    status                  TINYINT NOT NULL DEFAULT 1 COMMENT '1=Valid, 2=Expired, 3=Converted, 4=Rejected',
    executor_id             BIGINT NOT NULL COMMENT 'Sales who quoted',
    org_id                  BIGINT DEFAULT NULL,
    is_deleted              TINYINT NOT NULL DEFAULT 0,
    version                 INT NOT NULL DEFAULT 1,
    create_time             DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time             DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by              BIGINT DEFAULT NULL,
    updated_by              BIGINT DEFAULT NULL,

    UNIQUE KEY uk_quotation_no (quotation_no),
    INDEX idx_quotation_customer (customer_id),
    INDEX idx_quotation_status (status, valid_until)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Quotations';

-- Appointments
CREATE TABLE appointment (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    appointment_no          VARCHAR(20) NOT NULL,
    customer_id             BIGINT NOT NULL,
    appointment_time        DATETIME NOT NULL,
    org_id                  BIGINT NOT NULL COMMENT 'Which store',
    appointment_type        TINYINT DEFAULT 1 COMMENT '1=Experience, 2=View phone, 3=Installment',
    receiver_id             BIGINT DEFAULT NULL COMMENT 'FK to sys_user (receiver)',
    status                  TINYINT NOT NULL DEFAULT 1 COMMENT '1=Pending, 2=Confirmed, 3=Visited, 4=No-show, 5=Cancelled',
    remark                  VARCHAR(500) DEFAULT NULL,
    is_deleted              TINYINT NOT NULL DEFAULT 0,
    version                 INT NOT NULL DEFAULT 1,
    create_time             DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time             DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by              BIGINT DEFAULT NULL,
    updated_by              BIGINT DEFAULT NULL,

    UNIQUE KEY uk_appointment_no (appointment_no),
    INDEX idx_appointment_customer (customer_id),
    INDEX idx_appointment_org_time (org_id, appointment_time, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Appointments';

-- Message templates
CREATE TABLE message_template (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    template_name           VARCHAR(100) NOT NULL,
    template_type           VARCHAR(20) NOT NULL COMMENT 'WHATSAPP/SMS',
    content                 TEXT NOT NULL COMMENT 'Template content with {variables}',
    variables               VARCHAR(500) DEFAULT NULL COMMENT 'Variable names, comma separated',
    status                  TINYINT NOT NULL DEFAULT 1,
    is_deleted              TINYINT NOT NULL DEFAULT 0,
    version                 INT NOT NULL DEFAULT 1,
    create_time             DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time             DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by              BIGINT DEFAULT NULL,
    updated_by              BIGINT DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Message templates';
