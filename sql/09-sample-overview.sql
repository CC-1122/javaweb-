-- =====================================================================
-- 9 号模块数据补丁：样本-观察关联表 + 索引 + 演示数据（60 条）
-- 执行前提：schema.sql 与 init-data.sql 已执行；物种表已存在
-- 注意：演示数据依赖 species_id 1–10，其中 7–10 需由 3 号补充；
--       若暂时没有 7–10，可把 CASE 中的 7/8/9/10 改成 1/2/3/1。
-- =====================================================================

USE senzhi_platform;

-- 1) 样本与观察关联表：一份样本可被多条观察引用
CREATE TABLE IF NOT EXISTS biz_sample_relation (
  id         INT PRIMARY KEY AUTO_INCREMENT,
  sample_id  INT NOT NULL,
  obs_id     INT NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_sample_obs (sample_id, obs_id),
  KEY idx_obs (obs_id),
  KEY idx_sample (sample_id)
) ENGINE=InnoDB COMMENT='样本与观察关联';

-- 2) 筛选与聚合索引（已存在则跳过执行该行）
ALTER TABLE biz_sample ADD INDEX idx_media (media_type, deleted_flag);
ALTER TABLE biz_sample ADD INDEX idx_species_media (species_id, media_type);

-- 3) 清理旧演示数据（仅删除 demo- 开头的文件记录及其样本）
DELETE FROM biz_sample_relation;
DELETE FROM biz_sample WHERE file_id IN (SELECT file_id FROM biz_file WHERE original_name LIKE 'demo-%');
DELETE FROM biz_file WHERE original_name LIKE 'demo-%';

-- 4) 生成 60 条有效样本 + 2 条已删除样本
DROP PROCEDURE IF EXISTS seed_demo_samples;
DELIMITER $$
CREATE PROCEDURE seed_demo_samples()
BEGIN
  DECLARE i INT DEFAULT 1;
  DECLARE mt VARCHAR(16);
  DECLARE sid INT;
  DECLARE fid INT;

  WHILE i <= 62 DO
    -- 1–40 图像，41–62 音频；61–62 用于演示逻辑删除
    SET mt = IF(i <= 40, 'IMAGE', 'AUDIO');

    -- 物种分布：4 待鉴定图 + 2 待鉴定音；植物无音频；物种 9/10 无图像
    SET sid = CASE
      WHEN i <= 4  THEN NULL
      WHEN i <= 10 THEN 1
      WHEN i <= 15 THEN 2
      WHEN i <= 19 THEN 3
      WHEN i <= 25 THEN 4
      WHEN i <= 30 THEN 5
      WHEN i <= 36 THEN 6
      WHEN i <= 38 THEN 7
      WHEN i <= 40 THEN 8
      WHEN i <= 42 THEN NULL
      WHEN i <= 45 THEN 1
      WHEN i <= 48 THEN 2
      WHEN i <= 50 THEN 3
      WHEN i <= 54 THEN 7
      WHEN i <= 58 THEN 8
      WHEN i = 59  THEN 9
      ELSE 10
    END;

    INSERT INTO biz_file (original_name, stored_path, file_type, mime_type, file_size, uploader_id)
    VALUES (
      CONCAT('demo-', i, IF(i <= 40, '.jpg', '.mp3')),
      CONCAT('classpath:static/media/', IF(i <= 40, 'image', 'audio'),
             '/demo-', i, IF(i <= 40, '.jpg', '.mp3')),
      mt,
      IF(i <= 40, 'image/jpeg', 'audio/mpeg'),
      102400,
      ELT(1 + (i % 5), 10, 11, 6, 7, 9)
    );
    SET fid = LAST_INSERT_ID();

    INSERT INTO biz_sample
      (file_id, species_id, media_type, collected_at, work_area_id, org_id,
       creator_id, audit_status, deleted_flag, created_at)
    VALUES (
      fid, sid, mt,
      DATE_SUB(NOW(), INTERVAL (62 - i) DAY),
      ELT(1 + (i % 3), 1, 2, 3),
      IF(i <= 30, 1, 2),
      ELT(1 + (i % 5), 10, 11, 6, 7, 9),
      1,
      IF(i > 60, 1, 0),
      NOW()
    );

    IF i = 1 OR i = 2 OR i = 3 THEN
      -- 前三条样本各关联两条观察（观察 1–5 来自 init-data）
      INSERT IGNORE INTO biz_sample_relation (sample_id, obs_id) VALUES (i, 1), (i, 2);
    END IF;

    SET i = i + 1;
  END WHILE;
END$$
DELIMITER ;

CALL seed_demo_samples();
DROP PROCEDURE seed_demo_samples;

-- 5) 对账（期望：total=60, images=40, audios=20, unidentified=6, deleted=2）
SELECT COUNT(*) AS total,
       SUM(media_type = 'IMAGE') AS images,
       SUM(media_type = 'AUDIO') AS audios,
       SUM(species_id IS NULL)   AS unidentified
FROM biz_sample WHERE deleted_flag = 0;

SELECT COUNT(*) AS deleted FROM biz_sample WHERE deleted_flag = 1;
SELECT COUNT(*) AS relations FROM biz_sample_relation;
SELECT COUNT(DISTINCT species_id) AS species_linked
FROM biz_sample WHERE deleted_flag = 0 AND species_id IS NOT NULL;
