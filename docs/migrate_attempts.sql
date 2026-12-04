-- 迁移：考试记录支持每人每卷 3 次答题机会
-- 执行方式：mysql -uroot -p --default-character-set=utf8mb4 < migrate_attempts.sql
USE exam_system;

-- 1. 增加 attempt_no 列（可重复执行）
SET @col_exists = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = 'exam_system' AND TABLE_NAME = 'exam_record' AND COLUMN_NAME = 'attempt_no');
SET @sql = IF(@col_exists = 0,
  'ALTER TABLE exam_record ADD COLUMN attempt_no INT NOT NULL DEFAULT 1 COMMENT ''第几次作答（1-3）'' AFTER exam_key',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 2. 旧数据 exam_key（userId:paperId）补上第几次后缀
UPDATE exam_record SET exam_key = CONCAT(exam_key, ':', attempt_no)
  WHERE exam_key NOT LIKE '%:%:%';

-- 3. 增加联合索引（可重复执行）
SET @idx_exists = (SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = 'exam_system' AND TABLE_NAME = 'exam_record' AND INDEX_NAME = 'idx_user_paper');
SET @sql = IF(@idx_exists = 0,
  'ALTER TABLE exam_record ADD INDEX idx_user_paper (user_id, paper_id)',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SELECT id, exam_key, attempt_no, status FROM exam_record;
