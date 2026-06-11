-- =====================================================
-- V5: Inventory tables (phone stock, stock-in, stock-out)
-- =====================================================

-- Phone stock (tracked by IMEI - each phone is an individual record)
CREATE TABLE phone_stock (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    imei                    VARCHAR(20) NOT NULL COMMENT 'Device IMEI',
    brand                   VARCHAR(50) NOT NULL COMMENT 'Apple, Samsung, etc.',
    model                   VARCHAR(100) NOT NULL COMMENT 'iPhone 15 Pro',
    color                   VARCHAR(50) DEFAULT NULL,
    storage                 VARCHAR(20) DEFAULT NULL COMMENT '256GB',
    battery_health          INT DEFAULT NULL COMMENT 'Battery health %',
    purchase_cost           DECIMAL(14,2) DEFAULT NULL COMMENT 'Cost price in NGN',
    sale_price              DECIMAL(14,2) DEFAULT NULL COMMENT 'Listing sale price',
    org_id                  BIGINT DEFAULT NULL COMMENT 'Current store location',
    status                  TINYINT NOT NULL DEFAULT 1 COMMENT '1=In stock, 2=Reserved, 3=Sold, 4=In repair',
    reserved_order_id       BIGINT DEFAULT NULL COMMENT 'FK to sales_order if reserved',
    sold_order_id           BIGINT DEFAULT NULL COMMENT 'FK to sales_order if sold',
    stock_in_date           DATE DEFAULT NULL,
    is_deleted              TINYINT NOT NULL DEFAULT 0,
    version                 INT NOT NULL DEFAULT 1,
    create_time             DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time             DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by              BIGINT DEFAULT NULL,
    updated_by              BIGINT DEFAULT NULL,

    UNIQUE KEY uk_imei (imei),
    INDEX idx_stock_org_status (org_id, status),
    INDEX idx_stock_brand_model (brand, model)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Phone inventory (by IMEI)';

-- Stock-in records
CREATE TABLE stock_in_record (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    stock_in_no             VARCHAR(20) NOT NULL,
    phone_stock_id          BIGINT NOT NULL,
    imei                    VARCHAR(20) DEFAULT NULL,
    brand                   VARCHAR(50) DEFAULT NULL,
    model                   VARCHAR(100) DEFAULT NULL,
    color                   VARCHAR(50) DEFAULT NULL,
    storage                 VARCHAR(20) DEFAULT NULL,
    battery_health          INT DEFAULT NULL,
    purchase_cost           DECIMAL(14,2) DEFAULT NULL,
    supplier                VARCHAR(100) DEFAULT NULL COMMENT 'Who supplied',
    org_id                  BIGINT DEFAULT NULL COMMENT 'Destination store',
    operator_id             BIGINT NOT NULL COMMENT 'Who registered',
    remark                  VARCHAR(500) DEFAULT NULL,
    is_deleted              TINYINT NOT NULL DEFAULT 0,
    version                 INT NOT NULL DEFAULT 1,
    create_time             DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time             DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by              BIGINT DEFAULT NULL,
    updated_by              BIGINT DEFAULT NULL,

    UNIQUE KEY uk_stock_in_no (stock_in_no),
    INDEX idx_stockin_phone (phone_stock_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Stock-in records';

-- Stock-out records
CREATE TABLE stock_out_record (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    stock_out_no            VARCHAR(20) NOT NULL,
    phone_stock_id          BIGINT NOT NULL,
    imei                    VARCHAR(20) DEFAULT NULL,
    brand                   VARCHAR(50) DEFAULT NULL,
    model                   VARCHAR(100) DEFAULT NULL,
    out_type                TINYINT NOT NULL COMMENT '1=Sale, 2=Transfer, 3=Repair, 4=Return',
    order_id                BIGINT DEFAULT NULL COMMENT 'FK to sales_order (if sale)',
    target_org_id           BIGINT DEFAULT NULL COMMENT 'Target store (if transfer)',
    org_id                  BIGINT DEFAULT NULL,
    operator_id             BIGINT NOT NULL,
    remark                  VARCHAR(500) DEFAULT NULL,
    is_deleted              TINYINT NOT NULL DEFAULT 0,
    version                 INT NOT NULL DEFAULT 1,
    create_time             DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time             DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by              BIGINT DEFAULT NULL,
    updated_by              BIGINT DEFAULT NULL,

    UNIQUE KEY uk_stock_out_no (stock_out_no),
    INDEX idx_stockout_phone (phone_stock_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Stock-out records';
