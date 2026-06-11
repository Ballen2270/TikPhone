-- =====================================================
-- V6: Seed data (roles, menus, admin user, dictionaries)
-- =====================================================

-- Seed roles
INSERT INTO sys_role (role_name, role_code, description) VALUES
('Boss', 'BOSS', 'Full access to all features'),
('Store Manager', 'STORE_MANAGER', 'Manage own store operations'),
('Sales', 'SALES', 'Manage assigned customers and follow-ups');

-- Seed admin user (password: admin123, BCrypt hash)
INSERT INTO sys_user (username, password, real_name, phone, org_id, status) VALUES
('admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'Admin', '+2348000000001', 1, 1);

-- Assign admin to BOSS role
INSERT INTO sys_user_role (user_id, role_id) VALUES (1, 1);

-- Seed org (HQ)
INSERT INTO sys_org (org_name, org_type, parent_id, address, status) VALUES
('TikPhone HQ', 1, 0, 'Lagos, Nigeria', 1);

-- Seed menus (permission tree)
INSERT INTO sys_menu (menu_name, menu_code, menu_type, parent_id, path, icon, permission, sort_order) VALUES
-- Top-level directories
('Dashboard', 'dashboard', 1, 0, '/dashboard', 'Monitor', 'dashboard:view', 1),
('CRM', 'crm', 1, 0, NULL, 'User', NULL, 2),
('Sales', 'sales', 1, 0, NULL, 'ShoppingCart', NULL, 3),
('Inventory', 'inventory', 1, 0, NULL, 'Box', NULL, 4),
('Integration', 'integration', 1, 0, NULL, 'Connection', NULL, 5),
('System', 'system', 1, 0, NULL, 'Setting', NULL, 6),

-- CRM menus
('Customer Management', 'crm:customer', 2, 7, '/customers', 'User', 'crm:customer:view', 1),
('Follow-up Records', 'crm:followup', 2, 7, '/follow-ups', 'Edit', 'crm:followup:view', 2),
('Quotation Management', 'crm:quotation', 2, 7, '/quotations', 'Money', 'crm:quotation:view', 3),
('Appointment Management', 'crm:appointment', 2, 7, '/appointments', 'Calendar', 'crm:appointment:view', 4),

-- CRM buttons
('Add Customer', 'crm:customer:add', 3, 13, NULL, NULL, 'crm:customer:add', 1),
('Edit Customer', 'crm:customer:edit', 3, 13, NULL, NULL, 'crm:customer:edit', 2),
('Delete Customer', 'crm:customer:delete', 3, 13, NULL, NULL, 'crm:customer:delete', 3),
('Assign Customer', 'crm:customer:assign', 3, 13, NULL, NULL, 'crm:customer:assign', 4),
('Add Follow-up', 'crm:followup:add', 3, 14, NULL, NULL, 'crm:followup:add', 1),

-- Sales menus
('Sales Orders', 'sales:order', 2, 8, '/orders', 'List', 'sales:order:view', 1),
('Installment Management', 'sales:installment', 2, 8, '/installments', 'CreditCard', 'sales:installment:view', 2),

-- Inventory menus
('Phone Inventory', 'inventory:stock', 2, 9, '/inventory', 'Iphone', 'inventory:stock:view', 1),
('Stock In', 'inventory:stockin', 2, 9, '/stock-in', 'Download', 'inventory:stockin:view', 2),
('Stock Out', 'inventory:stockout', 2, 9, '/stock-out', 'Upload', 'inventory:stockout:view', 3),

-- System menus
('Organization', 'system:org', 2, 11, NULL, 'OfficeBuilding', 'system:org:view', 1),
('User Management', 'system:user', 2, 11, NULL, 'UserFilled', 'system:user:view', 2),
('Role Management', 'system:role', 2, 11, NULL, 'Lock', 'system:role:view', 3),
('Data Dictionary', 'system:dict', 2, 11, NULL, 'Collection', 'system:dict:view', 4);

-- Assign all menus to BOSS role
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT 1, id FROM sys_menu WHERE is_deleted = 0;

-- Assign CRM + limited menus to SALES role
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT 3, id FROM sys_menu WHERE menu_code IN (
    'crm', 'crm:customer', 'crm:followup', 'crm:quotation', 'crm:appointment',
    'crm:customer:add', 'crm:customer:edit', 'crm:followup:add',
    'sales:order', 'dashboard'
);

-- Seed dictionaries
INSERT INTO sys_dict (dict_type, dict_label, dict_value, sort_order) VALUES
('customer_source', 'TikTok', 'tiktok', 1),
('customer_source', 'WhatsApp', 'whatsapp', 2),
('customer_source', 'Referral', 'referral', 3),
('customer_source', 'Walk-in', 'walk_in', 4),
('customer_source', 'Other', 'other', 5),
('phone_brand', 'Apple', 'apple', 1),
('phone_brand', 'Samsung', 'samsung', 2),
('phone_brand', 'Google', 'google', 3),
('phone_brand', 'OnePlus', 'oneplus', 4),
('phone_brand', 'Xiaomi', 'xiaomi', 5),
('phone_brand', 'Other', 'other', 6),
('region', 'Lagos', 'lagos', 1),
('region', 'Abuja', 'abuja', 2),
('region', 'Port Harcourt', 'port_harcourt', 3),
('region', 'Kano', 'kano', 4),
('region', 'Ibadan', 'ibadan', 5),
('region', 'Other', 'other', 6),
('follow_up_type', 'Phone Call', '1', 1),
('follow_up_type', 'WhatsApp', '2', 2),
('follow_up_type', 'Store Visit', '3', 3),
('follow_up_type', 'Home Visit', '4', 4);
