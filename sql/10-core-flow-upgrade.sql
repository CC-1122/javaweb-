-- 识图/知音专家复核流程升级。可在已有 senzhi_platform 数据库上重复执行。
USE senzhi_platform;

SET @ddl = (SELECT IF(
    COUNT(*) = 0,
    'ALTER TABLE identify_result ADD COLUMN review_status VARCHAR(20) NOT NULL DEFAULT ''NOT_REQUESTED'' COMMENT ''NOT_REQUESTED / PENDING / COMPLETED'' AFTER created_at',
    'SELECT 1')
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'identify_result' AND COLUMN_NAME = 'review_status');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (SELECT IF(
    COUNT(*) = 0,
    'ALTER TABLE identify_result ADD COLUMN review_background TEXT NULL COMMENT ''用户提交的复核背景'' AFTER review_status',
    'SELECT 1')
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'identify_result' AND COLUMN_NAME = 'review_background');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (SELECT IF(
    COUNT(*) = 0,
    'ALTER TABLE identify_result ADD COLUMN review_requested_at DATETIME NULL AFTER review_background',
    'SELECT 1')
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'identify_result' AND COLUMN_NAME = 'review_requested_at');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

UPDATE identify_result SET review_status = 'COMPLETED'
WHERE review_status = 'NOT_REQUESTED'
  AND EXISTS (SELECT 1 FROM biz_verification v
              WHERE v.target_type = 'IDENTIFY' AND v.target_id = identify_result.result_id);
