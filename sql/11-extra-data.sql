-- ============================================================
-- 11-extra-data.sql  作业区分区 + 扩展识图类型 + 素材体积校正
-- 可重复执行（幂等）：只清理并重建本脚本涉及的分区、68/69 号文件与 7/8 号识别任务
-- 依赖：schema.sql、init-data.sql、09-sample-overview.sql
-- ============================================================
SET NAMES utf8mb4;

-- ---------- 作业区分区（作业区 1/2/3 各 2 个分区） ----------
DELETE FROM field_sub_area WHERE sub_area_id BETWEEN 1 AND 6;
INSERT INTO field_sub_area (sub_area_id, area_id, name, boundary_json, version_no, status) VALUES
(1, 1, 'A1 西区（东门—主楼）', '{"coordinates":[[116.3420,40.0100],[116.3463,40.0100],[116.3463,40.0128],[116.3420,40.0128],[116.3420,40.0100]]}', 1, 1),
(2, 1, 'A2 东区（西南小树林）', '{"coordinates":[[116.3420,40.0128],[116.3463,40.0128],[116.3463,40.0150],[116.3420,40.0150],[116.3420,40.0128]]}', 1, 1),
(3, 2, 'B1 山脚带', '{"coordinates":[[116.2600,40.0400],[116.2650,40.0400],[116.2650,40.0430],[116.2600,40.0430],[116.2600,40.0400]]}', 1, 1),
(4, 2, 'B2 山脊带', '{"coordinates":[[116.2600,40.0430],[116.2650,40.0430],[116.2650,40.0460],[116.2600,40.0460],[116.2600,40.0430]]}', 1, 1),
(5, 3, 'C1 湖面东区', '{"coordinates":[[115.8700,40.4050],[115.8765,40.4050],[115.8765,40.4100],[115.8700,40.4100],[115.8700,40.4050]]}', 1, 1),
(6, 3, 'C2 芦苇湿地区', '{"coordinates":[[115.8700,40.4100],[115.8765,40.4100],[115.8765,40.4150],[115.8700,40.4150],[115.8700,40.4100]]}', 1, 1);

-- 观察记录归属到分区
UPDATE biz_observation SET sub_area_id = 1 WHERE obs_id IN (1,2);
UPDATE biz_observation SET sub_area_id = 3 WHERE obs_id = 3;
UPDATE biz_observation SET sub_area_id = 4 WHERE obs_id = 4;
UPDATE biz_observation SET sub_area_id = 5 WHERE obs_id = 5;

-- ---------- 示例音频改指向真实鸟鸣（原 demo3.wav 为占位文件） ----------
UPDATE biz_file SET original_name='demo-46.mp3', stored_path='classpath:static/media/audio/demo-46.mp3', mime_type='audio/mpeg', file_size=213504 WHERE file_id=3;

-- 演示音频均为 MP3，修正早期登记为 audio/wav 的 MIME 类型
UPDATE biz_file SET mime_type='audio/mpeg' WHERE mime_type='audio/wav' AND stored_path LIKE '%.mp3';

-- ---------- 个体比对 / 无人机计数 样例文件 ----------
DELETE FROM identify_result WHERE result_id IN (11,12,13) OR task_id IN (7,8);
DELETE FROM identify_task WHERE task_id IN (7,8);
DELETE FROM biz_file WHERE file_id IN (68,69);
INSERT INTO biz_file (file_id, original_name, stored_path, file_type, mime_type, file_size, uploader_id) VALUES
(68, 'individual-pica-1.jpg', 'classpath:static/media/image/individual-pica-1.jpg', 'IMAGE', 'image/jpeg', 121426, 10),
(69, 'drone-plot-1.jpg', 'classpath:static/media/image/drone-plot-1.jpg', 'IMAGE', 'image/jpeg', 250729, 10);

-- ---------- 识别任务：个体比对 + 无人机计数 ----------
INSERT INTO identify_task (task_id, submitter_id, media_type, sub_type, file_id, invoke_mode, status, started_at, finished_at) VALUES
(7, 10, 'IMAGE', 'INDIVIDUAL', 68, 'MOCK', 'SUCCESS', NOW(), NOW()),
(8, 10, 'IMAGE', 'DRONE_COUNT', 69, 'MOCK', 'SUCCESS', NOW(), NOW());

INSERT INTO identify_result (result_id, task_id, species_id, individual_id, score, rank_num, annot_json, source, created_at, review_status) VALUES
(11, 7, 1, 'IND-PICA-0007', 0.9200, 1, NULL, 'MOCK', NOW(), 'NOT_REQUESTED'),
(12, 7, 2, 'IND-PICA-0008', 0.4500, 2, NULL, 'MOCK', NOW(), 'NOT_REQUESTED'),
(13, 8, 1, NULL, 0.8500, 1, '{"count":12,"boxes":[{"x":0.18,"y":0.22,"width":0.08,"height":0.11},{"x":0.57,"y":0.43,"width":0.09,"height":0.12}],"note":"仅展示两个示例框，总数为模拟计数"}', 'MOCK', NOW(), 'NOT_REQUESTED');

-- ---------- 素材文件体积按实际文件校正 ----------
UPDATE biz_file SET file_size=415881 WHERE stored_path='classpath:static/media/image/demo-1.jpg';
UPDATE biz_file SET file_size=207172 WHERE stored_path='classpath:static/media/image/demo-2.jpg';
UPDATE biz_file SET file_size=213736 WHERE stored_path='classpath:static/media/image/demo-3.jpg';
UPDATE biz_file SET file_size=289570 WHERE stored_path='classpath:static/media/image/demo-4.jpg';
UPDATE biz_file SET file_size=102889 WHERE stored_path='classpath:static/media/image/demo-5.jpg';
UPDATE biz_file SET file_size=359234 WHERE stored_path='classpath:static/media/image/demo-6.jpg';
UPDATE biz_file SET file_size=96655 WHERE stored_path='classpath:static/media/image/demo-7.jpg';
UPDATE biz_file SET file_size=187026 WHERE stored_path='classpath:static/media/image/demo-8.jpg';
UPDATE biz_file SET file_size=176597 WHERE stored_path='classpath:static/media/image/demo-9.jpg';
UPDATE biz_file SET file_size=267581 WHERE stored_path='classpath:static/media/image/demo-10.jpg';
UPDATE biz_file SET file_size=131486 WHERE stored_path='classpath:static/media/image/demo-11.jpg';
UPDATE biz_file SET file_size=167279 WHERE stored_path='classpath:static/media/image/demo-12.jpg';
UPDATE biz_file SET file_size=170025 WHERE stored_path='classpath:static/media/image/demo-13.jpg';
UPDATE biz_file SET file_size=251279 WHERE stored_path='classpath:static/media/image/demo-14.jpg';
UPDATE biz_file SET file_size=131250 WHERE stored_path='classpath:static/media/image/demo-15.jpg';
UPDATE biz_file SET file_size=77127 WHERE stored_path='classpath:static/media/image/demo-16.jpg';
UPDATE biz_file SET file_size=217310 WHERE stored_path='classpath:static/media/image/demo-17.jpg';
UPDATE biz_file SET file_size=121669 WHERE stored_path='classpath:static/media/image/demo-18.jpg';
UPDATE biz_file SET file_size=297920 WHERE stored_path='classpath:static/media/image/demo-19.jpg';
UPDATE biz_file SET file_size=200498 WHERE stored_path='classpath:static/media/image/demo-20.jpg';
UPDATE biz_file SET file_size=126643 WHERE stored_path='classpath:static/media/image/demo-21.jpg';
UPDATE biz_file SET file_size=200291 WHERE stored_path='classpath:static/media/image/demo-22.jpg';
UPDATE biz_file SET file_size=235983 WHERE stored_path='classpath:static/media/image/demo-23.jpg';
UPDATE biz_file SET file_size=299009 WHERE stored_path='classpath:static/media/image/demo-24.jpg';
UPDATE biz_file SET file_size=293566 WHERE stored_path='classpath:static/media/image/demo-25.jpg';
UPDATE biz_file SET file_size=286020 WHERE stored_path='classpath:static/media/image/demo-26.jpg';
UPDATE biz_file SET file_size=208611 WHERE stored_path='classpath:static/media/image/demo-27.jpg';
UPDATE biz_file SET file_size=313784 WHERE stored_path='classpath:static/media/image/demo-28.jpg';
UPDATE biz_file SET file_size=330244 WHERE stored_path='classpath:static/media/image/demo-29.jpg';
UPDATE biz_file SET file_size=389219 WHERE stored_path='classpath:static/media/image/demo-30.jpg';
UPDATE biz_file SET file_size=295386 WHERE stored_path='classpath:static/media/image/demo-31.jpg';
UPDATE biz_file SET file_size=226817 WHERE stored_path='classpath:static/media/image/demo-32.jpg';
UPDATE biz_file SET file_size=296100 WHERE stored_path='classpath:static/media/image/demo-33.jpg';
UPDATE biz_file SET file_size=125999 WHERE stored_path='classpath:static/media/image/demo-34.jpg';
UPDATE biz_file SET file_size=351178 WHERE stored_path='classpath:static/media/image/demo-35.jpg';
UPDATE biz_file SET file_size=159092 WHERE stored_path='classpath:static/media/image/demo-36.jpg';
UPDATE biz_file SET file_size=297684 WHERE stored_path='classpath:static/media/image/demo-37.jpg';
UPDATE biz_file SET file_size=123868 WHERE stored_path='classpath:static/media/image/demo-38.jpg';
UPDATE biz_file SET file_size=418852 WHERE stored_path='classpath:static/media/image/demo-39.jpg';
UPDATE biz_file SET file_size=126827 WHERE stored_path='classpath:static/media/image/demo-40.jpg';
UPDATE biz_file SET file_size=682752 WHERE stored_path='classpath:static/media/audio/demo-41.mp3';
UPDATE biz_file SET file_size=253068 WHERE stored_path='classpath:static/media/audio/demo-42.mp3';
UPDATE biz_file SET file_size=286545 WHERE stored_path='classpath:static/media/audio/demo-43.mp3';
UPDATE biz_file SET file_size=607224 WHERE stored_path='classpath:static/media/audio/demo-44.mp3';
UPDATE biz_file SET file_size=230451 WHERE stored_path='classpath:static/media/audio/demo-45.mp3';
UPDATE biz_file SET file_size=213504 WHERE stored_path='classpath:static/media/audio/demo-46.mp3';
UPDATE biz_file SET file_size=627619 WHERE stored_path='classpath:static/media/audio/demo-47.mp3';
UPDATE biz_file SET file_size=245897 WHERE stored_path='classpath:static/media/audio/demo-48.mp3';
UPDATE biz_file SET file_size=192507 WHERE stored_path='classpath:static/media/audio/demo-49.mp3';
UPDATE biz_file SET file_size=50393 WHERE stored_path='classpath:static/media/audio/demo-50.mp3';
UPDATE biz_file SET file_size=530852 WHERE stored_path='classpath:static/media/audio/demo-51.mp3';
UPDATE biz_file SET file_size=84834 WHERE stored_path='classpath:static/media/audio/demo-52.mp3';
UPDATE biz_file SET file_size=431029 WHERE stored_path='classpath:static/media/audio/demo-53.mp3';
UPDATE biz_file SET file_size=200032 WHERE stored_path='classpath:static/media/audio/demo-54.mp3';
UPDATE biz_file SET file_size=317300 WHERE stored_path='classpath:static/media/audio/demo-55.mp3';
UPDATE biz_file SET file_size=351155 WHERE stored_path='classpath:static/media/audio/demo-56.mp3';
UPDATE biz_file SET file_size=220752 WHERE stored_path='classpath:static/media/audio/demo-57.mp3';
UPDATE biz_file SET file_size=905996 WHERE stored_path='classpath:static/media/audio/demo-58.mp3';
UPDATE biz_file SET file_size=344886 WHERE stored_path='classpath:static/media/audio/demo-59.mp3';
UPDATE biz_file SET file_size=61654 WHERE stored_path='classpath:static/media/audio/demo-60.mp3';
UPDATE biz_file SET file_size=132391 WHERE stored_path='classpath:static/media/audio/demo-61.mp3';
UPDATE biz_file SET file_size=108840 WHERE stored_path='classpath:static/media/audio/demo-62.mp3';
UPDATE biz_file SET file_size=151839 WHERE stored_path='classpath:static/media/image/demo1.jpg';
UPDATE biz_file SET file_size=228405 WHERE stored_path='classpath:static/media/image/demo2.jpg';
UPDATE biz_file SET file_size=250729 WHERE stored_path='classpath:static/media/image/drone-plot-1.jpg';
UPDATE biz_file SET file_size=121426 WHERE stored_path='classpath:static/media/image/individual-pica-1.jpg';

-- 校验：分区数、识别类型数
SELECT COUNT(*) AS sub_areas FROM field_sub_area;
SELECT sub_type, COUNT(*) AS cnt FROM identify_task GROUP BY sub_type;
