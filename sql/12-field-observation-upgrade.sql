-- 8 号 移动定位与野外采集：观察表增量升级 + 演示数据补足
-- 说明：
--   1. 本脚本只对 biz_observation 增加列，不重建表，可重复执行（已存在同名列则跳过）。
--   2. 新增列用于「定位精度判定」「手工补位留痕」「任务计划版本核对」。
--   3. 末尾把演示观察数据补到 20 条（原 init-data.sql 只有 5 条），并补 2 条手工补位待审批样例。
-- 用法：
--   mysql -uroot -p123456 senzhi_platform < sql/12-field-observation-upgrade.sql

SET @db := 'senzhi_platform';

-- ---------- 1. 增加列（幂等） ----------
SET @sql := IF(
  (SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = @db AND table_name = 'biz_observation' AND column_name = 'task_version') = 0,
  'ALTER TABLE `biz_observation` ADD COLUMN `task_version` int DEFAULT NULL COMMENT ''提交时的任务计划版本'' AFTER `site_id`',
  'SELECT ''task_version exists''');
PREPARE st FROM @sql; EXECUTE st; DEALLOCATE PREPARE st;

SET @sql := IF(
  (SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = @db AND table_name = 'biz_observation' AND column_name = 'raw_lng') = 0,
  'ALTER TABLE `biz_observation` ADD COLUMN `raw_lng` decimal(11,8) DEFAULT NULL COMMENT ''定位原始经度（手工补位前）'' AFTER `lat`',
  'SELECT ''raw_lng exists''');
PREPARE st FROM @sql; EXECUTE st; DEALLOCATE PREPARE st;

SET @sql := IF(
  (SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = @db AND table_name = 'biz_observation' AND column_name = 'raw_lat') = 0,
  'ALTER TABLE `biz_observation` ADD COLUMN `raw_lat` decimal(10,8) DEFAULT NULL COMMENT ''定位原始纬度（手工补位前）'' AFTER `raw_lng`',
  'SELECT ''raw_lat exists''');
PREPARE st FROM @sql; EXECUTE st; DEALLOCATE PREPARE st;

SET @sql := IF(
  (SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = @db AND table_name = 'biz_observation' AND column_name = 'manual_reason') = 0,
  'ALTER TABLE `biz_observation` ADD COLUMN `manual_reason` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT ''手工补位原因''',
  'SELECT ''manual_reason exists''');
PREPARE st FROM @sql; EXECUTE st; DEALLOCATE PREPARE st;

SET @sql := IF(
  (SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = @db AND table_name = 'biz_observation' AND column_name = 'fix_status') = 0,
  'ALTER TABLE `biz_observation` ADD COLUMN `fix_status` tinyint NOT NULL DEFAULT ''0'' COMMENT ''补位审批：0 无补位 / 1 待审批 / 2 已通过 / 3 已驳回''',
  'SELECT ''fix_status exists''');
PREPARE st FROM @sql; EXECUTE st; DEALLOCATE PREPARE st;

SET @sql := IF(
  (SELECT COUNT(*) FROM information_schema.statistics
    WHERE table_schema = @db AND table_name = 'biz_observation' AND index_name = 'idx_fix_status') = 0,
  'ALTER TABLE `biz_observation` ADD KEY `idx_fix_status` (`fix_status`)',
  'SELECT ''idx_fix_status exists''');
PREPARE st FROM @sql; EXECUTE st; DEALLOCATE PREPARE st;

-- ---------- 2. 演示观察数据补到 20 条 ----------
-- 复用 init-data.sql 的单位 1/2、任务 1/2/4、点位 2/3/4/6/7/9/10 与作业人员 6/7/9/10/11。
INSERT INTO `biz_observation`
(`obs_id`, `observer_id`, `org_id`, `task_id`, `area_id`, `sub_area_id`, `site_id`, `task_version`,
 `species_id`, `tentative_name`, `obs_date`, `quantity`, `habitat`, `behavior`,
 `lng`, `lat`, `raw_lng`, `raw_lat`, `loc_source`, `loc_precision`, `manual_reason`, `fix_status`,
 `description`, `public_scope`, `audit_status`, `deleted_flag`, `created_at`)
VALUES
(6, 6, 1, 1, 1, NULL, 4, 1, 4, NULL, '2025-11-03', 3, '校园小树林', '静止', 116.34260000, 40.01340000, NULL, NULL, 'GPS', 4.60, NULL, 0, '西南小树林蒙古栎群，胸径约 25cm', 'PRIVATE', 1, 0, '2026-12-01 21:39:32'),
(7, 6, 1, 1, 1, NULL, 2, 1, NULL, '杨树（待鉴定）', '2025-11-05', 1, '林荫道', '静止', 116.34330000, 40.01090000, NULL, NULL, 'GPS', 38.20, NULL, 0, '叶片掌状，疑似杨属，待专家鉴定', 'PRIVATE', 0, 0, '2026-12-01 21:39:32'),
(8, 6, 1, 1, 1, NULL, 3, 1, NULL, '榆树（待鉴定）', '2025-11-05', 2, '广场绿化带', '静止', 116.34620000, 40.01190000, NULL, NULL, 'GPS', 52.40, '广场内侧遮挡，GPS 精度不足，按教学楼台阶参照物手工补位', 1, '定位精度 52m 超过阈值，采用地图与参照物补位', 'PRIVATE', 0, 0, '2026-12-01 21:39:32'),
(9, 7, 1, 2, 2, NULL, 6, 1, 1, NULL, '2025-11-07', 2, '山地针阔混交林', '鸣叫', 116.26510000, 40.04110000, NULL, NULL, 'GPS', 5.80, NULL, 0, '山脚竹林内有喜鹊鸣叫', 'PRIVATE', 1, 0, '2026-12-01 21:39:32'),
(10, 7, 1, 2, 2, NULL, 7, 1, 3, NULL, '2025-11-08', 1, '山脊裸岩区', '滑翔', 116.26660000, 40.04260000, NULL, NULL, 'GPS', 4.20, NULL, 0, '山脊上升气流处滑翔约 2 分钟', 'PRIVATE', 1, 0, '2026-12-01 21:39:32'),
(11, 7, 1, 2, 2, NULL, 7, 1, NULL, '柳莺（待鉴定）', '2025-11-09', 4, '灌丛', '觅食', 116.26670000, 40.04270000, NULL, NULL, 'GPS', 26.10, NULL, 0, '体型小、羽色偏黄绿，成群活动于灌丛', 'PRIVATE', 0, 0, '2026-12-01 21:39:32'),
(12, 7, 1, 2, 2, NULL, 6, 1, 1, NULL, '2025-11-10', 5, '林缘草地', '行走觅食', 116.26540000, 40.04140000, NULL, NULL, 'GPS', 9.30, NULL, 0, '林缘草地 5 只喜鹊，其中 2 只亚成体', 'PRIVATE', 1, 0, '2026-12-01 21:39:32'),
(13, 9, 2, 4, 3, NULL, 9, 1, 10, NULL, '2025-12-04', 18, '湖面开阔水域', '游泳', 115.87570000, 40.41060000, NULL, NULL, 'GPS', 7.40, NULL, 0, '湖面东侧 18 只雁形目，含成体与亚成体', 'PRIVATE', 1, 0, '2026-12-01 21:39:32'),
(14, 9, 2, 4, 3, NULL, 10, 1, NULL, '绿头鸭（待鉴定）', '2025-12-04', 12, '芦苇边缘', '取食', 115.87840000, 40.41140000, NULL, NULL, 'GPS', 41.50, NULL, 0, '芦苇丛边取食，头部偏绿，待专家确认', 'PRIVATE', 0, 0, '2026-12-01 21:39:32'),
(15, 9, 2, 4, 3, NULL, 10, 1, 10, NULL, '2025-12-05', 6, '浅滩', '警觉站立', 115.87860000, 40.41160000, NULL, NULL, 'GPS', 11.20, NULL, 0, '浅滩处 6 只雁形目，见人后游向芦苇后侧', 'PRIVATE', 0, 0, '2026-12-01 21:39:32'),
(16, 10, 1, 1, 1, NULL, 2, 1, 4, NULL, '2025-11-04', 1, '校园林荫', '静止', 116.34310000, 40.01070000, NULL, NULL, 'MAP', NULL, NULL, 0, '手机无 GPS 信号，按地图取点补位', 'PRIVATE', 1, 0, '2026-12-01 21:39:32'),
(17, 10, 1, 1, 1, NULL, 3, 1, NULL, '法桐（待鉴定）', '2025-11-04', 2, '广场绿化', '静止', 116.34640000, 40.01210000, NULL, NULL, 'GPS', 18.70, NULL, 0, '叶片宽大、树皮斑驳，疑似悬铃木属', 'PRIVATE', 0, 0, '2026-12-01 21:39:32'),
(18, 11, 1, 1, 1, NULL, 4, 1, NULL, '构树（待鉴定）', '2025-11-06', 3, '校园西南小树林', '静止', 116.34270000, 40.01330000, NULL, NULL, 'GPS', 6.80, NULL, 0, '小树林边缘 3 株，叶背灰白', 'PRIVATE', 0, 0, '2026-12-01 21:39:32'),
(19, 11, 1, 1, 1, NULL, 2, 1, 1, NULL, '2025-11-07', 2, '校园草坪', '跳跃觅食', 116.34350000, 40.01060000, NULL, NULL, 'GPS', 15.30, NULL, 0, '草坪上 2 只喜鹊，被行人惊扰后飞离', 'PRIVATE', 1, 0, '2026-12-01 21:39:32'),
(20, 6, 1, 1, 1, NULL, 3, 1, NULL, '麻雀（待鉴定）', '2025-11-08', 9, '教学楼墙面', '停歇', 116.34630000, 40.01200000, NULL, NULL, 'GPS', 22.00, NULL, 0, '教学楼外墙缝隙附近 9 只麻雀聚集', 'PRIVATE', 0, 0, '2026-12-01 21:39:32')
ON DUPLICATE KEY UPDATE `obs_id` = `obs_id`;
