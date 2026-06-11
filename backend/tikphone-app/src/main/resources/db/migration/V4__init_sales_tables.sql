-- =====================================================
-- V4: Sales tables (orders, installments, employee stats)
-- =====================================================

-- Sales orders
CREATE TABLE sales_order (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_no                VARCHAR(20) NOT NULL COMMENT 'e.g. ORD-0605-001',
    customer_id             BIGINT NOT NULL,
    org_id                  BIGINT NOT NULL,
    phone_stock_id          BIGINT DEFAULT NULL COMMENT 'FK to phone_stock',
    imei                    VARCHAR(20) DEFAULT NULL COMMENT 'Device IMEI (snapshot)',
    model_name              VARCHAR(100) DEFAULT NULL COMMENT 'Device model (snapshot)',
    total_amount            DECIMAL(14,2) NOT NULL,
    payment_type            TINYINT NOT NULL COMMENT '1=Full, 2=Installment',
    installment_id          BIGINT DEFAULT NULL COMMENT 'FK to installment_contract',
    sales_user_id           BIGINT NOT NULL COMMENT 'Sales person',
    status                  TINYINT NOT NULL DEFAULT 1 COMMENT '1=Pending, 2=Deposit paid, 3=Installment pending, 4=Closed, 5=Cancelled',
    paid_amount             DECIMAL(14,2) NOT NULL DEFAULT 0,
    order_time              DATETIME DEFAULT NULL,
    remark                  VARCHAR(500) DEFAULT NULL,
    is_deleted              TINYINT NOT NULL DEFAULT 0,
    version                 INT NOT NULL DEFAULT 1,
    create_time             DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time             DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by              BIGINT DEFAULT NULL,
    updated_by              BIGINT DEFAULT NULL,

    UNIQUE KEY uk_order_no (order_no),
    INDEX idx_order_customer (customer_id),
    INDEX idx_order_sales_user (sales_user_id),
    INDEX idx_order_org_status (org_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Sales orders';

-- Installment contracts
CREATE TABLE installment_contract (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    contract_no             VARCHAR(20) NOT NULL COMMENT 'e.g. INST-0605-001',
    order_id                BIGINT NOT NULL COMMENT 'FK to sales_order',
    customer_id             BIGINT NOT NULL,
    org_id                  BIGINT DEFAULT NULL,
    model_name              VARCHAR(100) DEFAULT NULL,
    platform                VARCHAR(50) DEFAULT NULL COMMENT 'e.g. MTN MoMo, PalmPay',
    total_amount            DECIMAL(14,2) NOT NULL,
    down_payment            DECIMAL(14,2) NOT NULL,
    remaining_amount        DECIMAL(14,2) NOT NULL,
    terms                   INT NOT NULL COMMENT 'Number of months',
    monthly_payment         DECIMAL(14,2) NOT NULL,
    paid_amount             DECIMAL(14,2) NOT NULL DEFAULT 0,
    remaining_payments      INT DEFAULT NULL,
    next_payment_date       DATETIME NOT NULL,
    status                  TINYINT NOT NULL DEFAULT 1 COMMENT '1=Reviewing, 2=Active, 3=Settled, 4=Overdue, 5=Defaulted',
    is_deleted              TINYINT NOT NULL DEFAULT 0,
    version                 INT NOT NULL DEFAULT 1,
    create_time             DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time             DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by              BIGINT DEFAULT NULL,
    updated_by              BIGINT DEFAULT NULL,

    UNIQUE KEY uk_contract_no (contract_no),
    INDEX idx_installment_customer (customer_id),
    INDEX idx_installment_order (order_id),
    INDEX idx_installment_status_date (status, next_payment_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Installment contracts';

-- Installment payment records
CREATE TABLE installment_payment (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    contract_id             BIGINT NOT NULL,
    period_number           INT NOT NULL COMMENT 'Which month payment',
    amount                  DECIMAL(14,2) NOT NULL,
    payment_date            DATETIME DEFAULT NULL,
    payment_method          VARCHAR(50) DEFAULT NULL COMMENT 'e.g. MTN MoMo, Cash',
    status                  TINYINT NOT NULL DEFAULT 1 COMMENT '1=Pending, 2=Paid, 3=Overdue, 4=Waived',
    remark                  VARCHAR(500) DEFAULT NULL,
    create_time             DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time             DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    INDEX idx_payment_contract (contract_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Installment payment records';

-- Employee daily statistics
CREATE TABLE employee_daily_stat (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id                 BIGINT NOT NULL,
    org_id                  BIGINT DEFAULT NULL,
    stat_date               DATE NOT NULL,
    new_customers           INT NOT NULL DEFAULT 0,
    replied_customers       INT NOT NULL DEFAULT 0,
    followed_customers      INT NOT NULL DEFAULT 0,
    visited_customers       INT NOT NULL DEFAULT 0,
    closed_customers        INT NOT NULL DEFAULT 0,
    sales_amount            DECIMAL(14,2) NOT NULL DEFAULT 0,

    UNIQUE KEY uk_user_date (user_id, stat_date),
    INDEX idx_stat_org_date (org_id, stat_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Employee daily statistics';
