-- 迁移：用户可配置答题次数（管理员/老师可调整，默认 3 次）
-- 执行方式：mysql -uroot -p --default-character-set=utf8mb4 < migrate_attempt_limit.sql
USE exam_system;

SET @col_exists = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = 'exam_system' AND TABLE_NAME = 'sys_user' AND COLUMN_NAME = 'attempt_limit');
SET @sql = IF(@col_exists = 0,
  'ALTER TABLE sys_user ADD COLUMN attempt_limit INT NOT NULL DEFAULT 3 COMMENT ''答题次数上限（默认3）'' AFTER status',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 已有用户补齐默认值（若列为 NULL）
UPDATE sys_user SET attempt_limit = 3 WHERE attempt_limit IS NULL OR attempt_limit <= 0;

SELECT id, username, role, attempt_limit FROM sys_user;
