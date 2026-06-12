-- =====================================================
-- V8: Fix V7 duplicate menu insertion and seed data issues
-- =====================================================
-- V7 re-inserted the top-level 'integration' menu that V6 already created,
-- causing unique key violation on sys_menu.uk_menu_code.
-- This migration safely repairs the damage for both fresh and existing DBs.
-- =====================================================

-- Step 1: Remove duplicate Integration menu rows (keep only the earliest one).
-- V6 inserted the 'integration' menu, V7 inserted it again.
-- We delete any duplicates beyond the first one.
DELETE m2 FROM sys_menu m2
INNER JOIN (
    SELECT menu_code, MIN(id) AS min_id
    FROM sys_menu
    WHERE menu_code = 'integration' AND is_deleted = 0
    GROUP BY menu_code
    HAVING COUNT(*) > 1
) dup ON m2.menu_code = dup.menu_code AND m2.id > dup.min_id AND m2.is_deleted = 0;

-- Step 2: Fix sub-menu parent_id references using JOIN instead of scalar subquery.
-- This is idempotent: only updates rows whose parent_id is still wrong (0 or NULL).
UPDATE sys_menu child
INNER JOIN sys_menu parent ON parent.menu_code = 'integration' AND parent.is_deleted = 0
SET child.parent_id = parent.id
WHERE child.menu_code IN ('integration:tiktok', 'integration:whatsapp', 'integration:analytics')
  AND child.is_deleted = 0
  AND (child.parent_id = 0 OR child.parent_id IS NULL OR child.parent_id != parent.id);

-- Step 3: Fix button permission parent_id references for TikTok menus.
UPDATE sys_menu child
INNER JOIN sys_menu parent ON parent.menu_code = 'integration:tiktok' AND parent.is_deleted = 0
SET child.parent_id = parent.id
WHERE child.menu_code IN ('integration:tiktok:auth', 'integration:tiktok:video', 'integration:tiktok:upload', 'integration:tiktok:ad')
  AND child.is_deleted = 0
  AND (child.parent_id = 0 OR child.parent_id IS NULL OR child.parent_id != parent.id);

-- Step 4: Fix button permission parent_id references for WhatsApp menus.
UPDATE sys_menu child
INNER JOIN sys_menu parent ON parent.menu_code = 'integration:whatsapp' AND parent.is_deleted = 0
SET child.parent_id = parent.id
WHERE child.menu_code IN ('integration:whatsapp:add', 'integration:whatsapp:edit', 'integration:whatsapp:delete')
  AND child.is_deleted = 0
  AND (child.parent_id = 0 OR child.parent_id IS NULL OR child.parent_id != parent.id);

-- Step 5: Clean up duplicate role_menu entries that may have been created by V7's
-- re-granting of integration permissions to BOSS role.
DELETE rm FROM sys_role_menu rm
INNER JOIN (
    SELECT role_id, menu_id, MIN(id) AS min_id
    FROM sys_role_menu
    GROUP BY role_id, menu_id
    HAVING COUNT(*) > 1
) dup ON rm.role_id = dup.role_id AND rm.menu_id = dup.menu_id AND rm.id > dup.min_id;

-- Step 6: Grant Integration permissions to BOSS role if missing (idempotent).
-- Uses INSERT IGNORE to skip if already present.
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 1, id FROM sys_menu WHERE menu_code LIKE 'integration%' AND is_deleted = 0;

-- Step 7: Grant TikTok view + Analytics to STORE_MANAGER role if missing (idempotent).
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2, id FROM sys_menu
WHERE menu_code IN ('integration:tiktok', 'integration:analytics') AND is_deleted = 0;
