-- =====================================================================
-- 11-deploy-upgrade.sql
-- 作用：把已按 javaweb-1 建好的 senzhi_platform 升级到 javaweb- 可运行
-- 特性：不删表、不清数据；MySQL 5.7 / 8.0 通用；可重复执行
-- 建议：先跑 10-core-flow-upgrade.sql（回填存量复核状态），再跑本脚本
-- =====================================================================
USE senzhi_platform;

-- 1) identify_result 复核字段（兜底，10 脚本里也有，重复执行安全）
SET @ddl = (SELECT IF(COUNT(*) = 0,
  'ALTER TABLE identify_result ADD COLUMN review_status VARCHAR(20) NOT NULL DEFAULT ''NOT_REQUESTED'' COMMENT ''NOT_REQUESTED / PENDING / COMPLETED'' AFTER created_at',
  'SELECT 1')
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'identify_result' AND COLUMN_NAME = 'review_status');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (SELECT IF(COUNT(*) = 0,
  'ALTER TABLE identify_result ADD COLUMN review_background TEXT NULL COMMENT ''用户提交的复核背景'' AFTER review_status',
  'SELECT 1')
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'identify_result' AND COLUMN_NAME = 'review_background');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (SELECT IF(COUNT(*) = 0,
  'ALTER TABLE identify_result ADD COLUMN review_requested_at DATETIME NULL AFTER review_background',
  'SELECT 1')
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'identify_result' AND COLUMN_NAME = 'review_requested_at');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 2) 样本-观察关联表（javaweb- 的 SampleQueryMapper 必需；原来只在 09 里建）
CREATE TABLE IF NOT EXISTS biz_sample_relation (
                                                   id         INT PRIMARY KEY AUTO_INCREMENT,
                                                   sample_id  INT NOT NULL,
                                                   obs_id     INT NOT NULL,
                                                   created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                                   UNIQUE KEY uk_sample_obs (sample_id, obs_id),
    KEY idx_obs (obs_id),
    KEY idx_sample (sample_id)
    ) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '样本与观察关联';

-- 3) 样本列表/统计索引（把 09 里的两条改成幂等版）
SET @ddl = (SELECT IF(COUNT(*) = 0,
  'ALTER TABLE biz_sample ADD INDEX idx_media (media_type, deleted_flag)',
  'SELECT 1')
  FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'biz_sample' AND INDEX_NAME = 'idx_media');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (SELECT IF(COUNT(*) = 0,
  'ALTER TABLE biz_sample ADD INDEX idx_species_media (species_id, media_type)',
  'SELECT 1')
  FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'biz_sample' AND INDEX_NAME = 'idx_species_media');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 4) 自检：期望 1 / 1 / 2
SELECT
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'identify_result'
       AND COLUMN_NAME = 'review_status') AS has_review_status,
    (SELECT COUNT(*) FROM information_schema.TABLES
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'biz_sample_relation') AS has_sample_relation,
    (SELECT COUNT(DISTINCT INDEX_NAME) FROM information_schema.STATISTICS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'biz_sample'
       AND INDEX_NAME IN ('idx_media','idx_species_media')) AS has_both_indexes;