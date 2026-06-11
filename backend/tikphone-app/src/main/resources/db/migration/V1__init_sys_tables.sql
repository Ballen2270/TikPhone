-- =====================================================
-- V1: System tables (org, user, role, menu, dict, logs)
-- =====================================================

CREATE DATABASE IF NOT EXISTS tikphone DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE tikphone;

-- Organization / Store
CREATE TABLE sys_org (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    org_name        VARCHAR(100) NOT NULL COMMENT 'Organization name',
    org_type        TINYINT NOT NULL DEFAULT 2 COMMENT '1=HQ, 2=Store',
    parent_id       BIGINT DEFAULT 0 COMMENT 'Parent org ID',
    address         VARCHAR(255) DEFAULT NULL COMMENT 'Address',
    phone           VARCHAR(20) DEFAULT NULL COMMENT 'Contact phone',
    status          TINYINT NOT NULL DEFAULT 1 COMMENT '1=Active, 0=Disabled',
    sort_order      INT DEFAULT 0,
    is_deleted      TINYINT NOT NULL DEFAULT 0,
    version         INT NOT NULL DEFAULT 1,
    create_time     DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time     DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by      BIGINT DEFAULT NULL,
    updated_by      BIGINT DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Organizations/Stores';

-- Users / Employees
CREATE TABLE sys_user (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    username        VARCHAR(50) NOT NULL COMMENT 'Login username',
    password        VARCHAR(255) NOT NULL COMMENT 'BCrypt hashed password',
    real_name       VARCHAR(50) NOT NULL COMMENT 'Display name',
    phone           VARCHAR(20) DEFAULT NULL COMMENT 'Phone number',
    email           VARCHAR(100) DEFAULT NULL,
    avatar          VARCHAR(500) DEFAULT NULL COMMENT 'Avatar URL',
    org_id          BIGINT DEFAULT NULL COMMENT 'Assigned store/org',
    status          TINYINT NOT NULL DEFAULT 1 COMMENT '1=Active, 0=Disabled, 2=Resigned',
    last_login_time DATETIME DEFAULT NULL,
    is_deleted      TINYINT NOT NULL DEFAULT 0,
    version         INT NOT NULL DEFAULT 1,
    create_time     DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time     DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by      BIGINT DEFAULT NULL,
    updated_by      BIGINT DEFAULT NULL,
    UNIQUE KEY uk_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='System users';

-- Roles
CREATE TABLE sys_role (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    role_name       VARCHAR(50) NOT NULL COMMENT 'Role display name',
    role_code       VARCHAR(50) NOT NULL COMMENT 'Role code (BOSS/STORE_MANAGER/SALES)',
    description     VARCHAR(255) DEFAULT NULL,
    status          TINYINT NOT NULL DEFAULT 1 COMMENT '1=Active, 0=Disabled',
    is_deleted      TINYINT NOT NULL DEFAULT 0,
    version         INT NOT NULL DEFAULT 1,
    create_time     DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time     DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by      BIGINT DEFAULT NULL,
    updated_by      BIGINT DEFAULT NULL,
    UNIQUE KEY uk_role_code (role_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Roles';

-- User-Role mapping (normalized RBAC)
CREATE TABLE sys_user_role (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT NOT NULL,
    role_id         BIGINT NOT NULL,
    UNIQUE KEY uk_user_role (user_id, role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='User-Role mapping';

-- Menu / Permissions
CREATE TABLE sys_menu (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    menu_name       VARCHAR(50) NOT NULL COMMENT 'Menu name',
    menu_code       VARCHAR(80) NOT NULL COMMENT 'Permission code e.g. crm:customer:view',
    menu_type       TINYINT NOT NULL COMMENT '1=Directory, 2=Menu, 3=Button',
    parent_id       BIGINT DEFAULT 0,
    path            VARCHAR(200) DEFAULT NULL COMMENT 'Frontend route path',
    icon            VARCHAR(50) DEFAULT NULL COMMENT 'Icon name',
    permission      VARCHAR(100) DEFAULT NULL COMMENT 'Permission identifier',
    sort_order      INT DEFAULT 0,
    status          TINYINT NOT NULL DEFAULT 1,
    is_deleted      TINYINT NOT NULL DEFAULT 0,
    version         INT NOT NULL DEFAULT 1,
    create_time     DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time     DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by      BIGINT DEFAULT NULL,
    updated_by      BIGINT DEFAULT NULL,
    UNIQUE KEY uk_menu_code (menu_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Menus/Permissions';

-- Role-Menu mapping
CREATE TABLE sys_role_menu (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    role_id         BIGINT NOT NULL,
    menu_id         BIGINT NOT NULL,
    UNIQUE KEY uk_role_menu (role_id, menu_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Role-Menu mapping';

-- Data dictionaries
CREATE TABLE sys_dict (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    dict_type       VARCHAR(50) NOT NULL COMMENT 'Dictionary type',
    dict_label      VARCHAR(100) NOT NULL COMMENT 'Display label',
    dict_value      VARCHAR(100) NOT NULL COMMENT 'Stored value',
    sort_order      INT DEFAULT 0,
    status          TINYINT NOT NULL DEFAULT 1,
    is_deleted      TINYINT NOT NULL DEFAULT 0,
    version         INT NOT NULL DEFAULT 1,
    create_time     DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time     DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by      BIGINT DEFAULT NULL,
    updated_by      BIGINT DEFAULT NULL,
    INDEX idx_dict_type (dict_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Data dictionaries';

-- Login audit log
CREATE TABLE sys_login_log (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT DEFAULT NULL,
    username        VARCHAR(50) DEFAULT NULL,
    login_time      DATETIME NOT NULL,
    ip              VARCHAR(50) DEFAULT NULL,
    user_agent      VARCHAR(500) DEFAULT NULL,
    status          TINYINT NOT NULL DEFAULT 1 COMMENT '1=Success, 0=Failed',
    message         VARCHAR(255) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Login audit log';

-- Operation audit log
CREATE TABLE sys_audit_log (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT DEFAULT NULL,
    username        VARCHAR(50) DEFAULT NULL,
    action          VARCHAR(50) NOT NULL COMMENT 'Action type',
    target_type     VARCHAR(50) DEFAULT NULL COMMENT 'Target entity type',
    target_id       BIGINT DEFAULT NULL COMMENT 'Target entity ID',
    detail          TEXT DEFAULT NULL COMMENT 'Change details',
    ip              VARCHAR(50) DEFAULT NULL,
    create_time     DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_audit_user (user_id),
    INDEX idx_audit_target (target_type, target_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Operation audit log';

-- ShedLock table for distributed scheduled tasks
CREATE TABLE IF NOT EXISTS shedlock (
    name       VARCHAR(64) NOT NULL,
    lock_until TIMESTAMP(3) NOT NULL,
    locked_at  TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    locked_by  VARCHAR(255) NOT NULL,
    PRIMARY KEY (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='ShedLock distributed lock';
