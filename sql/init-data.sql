-- =====================================================================
-- 森知平台  初始化与演示数据（修订版）
-- 统一密码: 123456  (BCrypt, cost=10)
--
-- 说明:
--   1) 只在 schema.sql 执行完、库为空时运行一次；脚本含唯一键，重复执行会报 Duplicate entry
--   2) 分类节点/样点使用显式主键，不依赖 AUTO_INCREMENT 偏移
--   3) 识别任务引用的 biz_file 记录在本脚本内一并插入，避免文件引用悬空
-- =====================================================================

SET NAMES utf8mb4;

USE senzhi_platform;

-- ---------- 1. 角色 ----------
INSERT INTO sys_role (role_code, role_name, description, is_super) VALUES
('SUPER_ADMIN', '超级管理员', '全系统权限', 1),
('ADMIN',       '系统管理员', '账号/单位/内容审核', 0),
('EXPERT',      '专家',       '复核/问答/物种共建', 0),
('WORKER',      '作业人员',   '野外采集/观察提交', 0),
('ORG_MGR',     '单位管理者', '本单位成员/项目/任务', 0),
('USER',        '注册用户',   '识图/知音/社区/收藏', 0);

-- ---------- 2. 用户 (密码 123456 -> BCrypt) ----------
-- BCrypt hash of "123456" (rounds=10)
-- $2a$10$Nc63IBh.uX2vLV2kQS0EKOv9Bb/VDJy27KC6fiAcOTWh9zHUbkE2a
INSERT INTO sys_user (username, password_hash, real_name, email, status) VALUES
('superadmin', '$2a$10$Nc63IBh.uX2vLV2kQS0EKOv9Bb/VDJy27KC6fiAcOTWh9zHUbkE2a', '超级管理员', 'super@senzhi.edu', 1),
('admin',      '$2a$10$Nc63IBh.uX2vLV2kQS0EKOv9Bb/VDJy27KC6fiAcOTWh9zHUbkE2a', '王管理',     'admin@senzhi.edu', 1),
('expert1',    '$2a$10$Nc63IBh.uX2vLV2kQS0EKOv9Bb/VDJy27KC6fiAcOTWh9zHUbkE2a', '李专家',     'expert1@senzhi.edu', 1),
('expert2',    '$2a$10$Nc63IBh.uX2vLV2kQS0EKOv9Bb/VDJy27KC6fiAcOTWh9zHUbkE2a', '张鸟类',     'expert2@senzhi.edu', 1),
('orgmgr_a',   '$2a$10$Nc63IBh.uX2vLV2kQS0EKOv9Bb/VDJy27KC6fiAcOTWh9zHUbkE2a', 'A单位长',   'mgr_a@senzhi.edu', 1),
('worker_a1',  '$2a$10$Nc63IBh.uX2vLV2kQS0EKOv9Bb/VDJy27KC6fiAcOTWh9zHUbkE2a', '作业小A1',   'w_a1@senzhi.edu', 1),
('worker_a2',  '$2a$10$Nc63IBh.uX2vLV2kQS0EKOv9Bb/VDJy27KC6fiAcOTWh9zHUbkE2a', '作业小A2',   'w_a2@senzhi.edu', 1),
('orgmgr_b',   '$2a$10$Nc63IBh.uX2vLV2kQS0EKOv9Bb/VDJy27KC6fiAcOTWh9zHUbkE2a', 'B单位长',   'mgr_b@senzhi.edu', 1),
('worker_b1',  '$2a$10$Nc63IBh.uX2vLV2kQS0EKOv9Bb/VDJy27KC6fiAcOTWh9zHUbkE2a', '作业小B1',   'w_b1@senzhi.edu', 1),
('user1',      '$2a$10$Nc63IBh.uX2vLV2kQS0EKOv9Bb/VDJy27KC6fiAcOTWh9zHUbkE2a', '游客小明',   'user1@senzhi.edu', 1),
('user2',      '$2a$10$Nc63IBh.uX2vLV2kQS0EKOv9Bb/VDJy27KC6fiAcOTWh9zHUbkE2a', '观鸟小红',   'user2@senzhi.edu', 1);

-- ---------- 3. 用户-角色 ----------
-- superadmin -> SUPER_ADMIN(1)
INSERT INTO sys_user_role (user_id, role_id, assigned_by) VALUES
(1, 1, 1),
(2, 2, 1),
(3, 3, 1), (3, 2, 1),  -- 李专家同时是ADMIN可演示审核
(4, 3, 1),
(5, 5, 1),
(6, 4, 5),
(7, 4, 5),
(8, 5, 1),
(9, 4, 8),
(10, 6, 1),
(11, 6, 1);

-- ---------- 4. 专家资料 ----------
INSERT INTO expert_profile (user_id, field_direction, bio, audit_status) VALUES
(3, '植物分类与植物生态', '植物学硕士，擅长华北地区被子植物分类', 1),
(4, '鸟类声学与行为学',   '鸟类声学博士，北京观鸟会顾问', 1);

-- ---------- 5. 单位 ----------
INSERT INTO org_organization (name, description, status) VALUES
('北京林业大学学生调查队', '教学实习单位', 1),
('北京野生动物保护协会',   '社会调查单位', 1);

INSERT INTO org_member (org_id, user_id, duty, status) VALUES
(1, 5, '单位管理者', 1),
(1, 6, '作业人员',   1),
(1, 7, '作业人员',   1),
(2, 8, '单位管理者', 1),
(2, 9, '作业人员',   1);

-- ---------- 6. 生物分类节点 ----------
-- 显式写 taxon_id：多行 INSERT 的 LAST_INSERT_ID() 返回首行 id，@bird_root + N 会整体错位
INSERT INTO taxon_node (taxon_id, parent_id, cn_name, latin_name, `rank`, category, sort_order, has_species) VALUES
-- 动物界 1-13
( 1, NULL, '动物界',      'Animalia',             'KINGDOM', 'ANIMAL', 1, 0),
( 2,    1, '脊椎动物门',  'Chordata',             'PHYLUM',  'ANIMAL', 1, 0),
( 3,    2, '鸟纲',        'Aves',                 'CLASS',   'ANIMAL', 1, 0),
( 4,    2, '哺乳纲',      'Mammalia',             'CLASS',   'ANIMAL', 2, 0),
( 5,    3, '雀形目',      'Passeriformes',        'ORDER',   'ANIMAL', 1, 0),
( 6,    3, '隼形目',      'Falconiformes',        'ORDER',   'ANIMAL', 2, 0),
( 7,    5, '鸦科',        'Corvidae',             'FAMILY',  'ANIMAL', 1, 0),
( 8,    5, '麻雀科',      'Passeridae',           'FAMILY',  'ANIMAL', 2, 0),
( 9,    7, '鸦属',        'Corvus',               'GENUS',   'ANIMAL', 1, 0),
(10,    8, '麻雀属',      'Passer',               'GENUS',   'ANIMAL', 1, 0),
(11,    9, '喜鹊',        'Pica pica',            'SPECIES', 'ANIMAL', 1, 1),
(12,   10, '树麻雀',      'Passer montanus',      'SPECIES', 'ANIMAL', 1, 1),
(13,    6, '金雕',        'Aquila chrysaetos',    'SPECIES', 'ANIMAL', 1, 1),
-- 植物界 14-28（银杏纲暂挂被子植物门下；如需严谨可再加"裸子植物门"节点）
(14, NULL, '植物界',      'Plantae',              'KINGDOM', 'PLANT',  2, 0),
(15,   14, '被子植物门',  'Angiosperms',          'PHYLUM',  'PLANT',  1, 0),
(16,   15, '双子叶纲',    'Magnoliopsida',        'CLASS',   'PLANT',  1, 0),
(17,   16, '壳斗目',      'Fagales',              'ORDER',   'PLANT',  1, 0),
(18,   17, '壳斗科',      'Fagaceae',             'FAMILY',  'PLANT',  1, 0),
(19,   18, '栎属',        'Quercus',              'GENUS',   'PLANT',  1, 0),
(20,   19, '蒙古栎',      'Quercus mongolica',    'SPECIES', 'PLANT',  1, 1),
(21,   16, '桑科',        'Moraceae',             'FAMILY',  'PLANT',  2, 0),
(22,   21, '榕属',        'Ficus',                'GENUS',   'PLANT',  1, 0),
(23,   22, '构树',        'Broussonetia papyrifera','SPECIES','PLANT',  1, 1),
(24,   15, '银杏纲',      'Ginkgoopsida',         'CLASS',   'PLANT',  2, 0),
(25,   24, '银杏目',      'Ginkgoales',           'ORDER',   'PLANT',  1, 0),
(26,   25, '银杏科',      'Ginkgoaceae',          'FAMILY',  'PLANT',  1, 0),
(27,   26, '银杏属',      'Ginkgo',               'GENUS',   'PLANT',  1, 0),
(28,   27, '银杏',        'Ginkgo biloba',        'SPECIES', 'PLANT',  1, 1);

-- ---------- 7. 物种档案 ----------
INSERT INTO biz_species (taxon_id, cn_name, latin_name, category, habitat, morphology, description, protection, source, maintainer_id) VALUES
(11, '喜鹊',     'Pica pica',       'ANIMAL', '城市公园、农田', '头黑肩白尾长',     '常见鸦科鸟类，适应性强', '无危',   '中国鸟类志', 3),
(12, '树麻雀',   'Passer montanus',  'ANIMAL', '人类聚居区',     '体型小，褐灰色',   '最常见的城市鸟类',       '无危',   '中国鸟类志', 3),
(13, '金雕',     'Aquila chrysaetos','ANIMAL', '山地草原',       '大型猛禽，暗褐色', '国家一级保护动物',       '一级保护', 'IUCN红色名录', 4),
(20, '蒙古栎',   'Quercus mongolica','PLANT', '山地森林',       '落叶乔木，叶倒卵形','华北主要阔叶树种',       '无危',   '中国植物志', 3),
(23, '构树',     'Broussonetia papyrifera','PLANT', '路旁沟边','树皮灰白色，叶常裂','适应性强的常见树种',     '无危',   '中国植物志', 3),
(28, '银杏',     'Ginkgo biloba',    'PLANT', '栽培/野生',      '银杏叶扇形独特',   '活化石，孑遗植物',       '濒危',   'IUCN红色名录', 3);

-- ---------- 8. 知识实体与关系 ----------
INSERT INTO knowledge_entity (entity_type, name, description, source) VALUES
('HABITAT', '城市公园', '人工绿化区域', '分类整理'),
('HABITAT', '山地森林', '海拔500-2000m林区', '分类整理'),
('HABITAT', '人类聚居区', '居民区、农田', '分类整理'),
('BEHAVIOR','食性杂食', '既吃植物也吃动物', '分类整理'),
('FOOD',   '植物种子', '主要食物之一',     '分类整理');

INSERT INTO knowledge_relation (subject_id, subject_type, relation_type, object_id, object_type, source) VALUES
(1, 'SPECIES', 'HABITAT_IN',  1, 'ENTITY', '分类整理'),  -- 喜鹊-城市公园
(1, 'SPECIES', 'EATS',        5, 'ENTITY', '分类整理'),  -- 喜鹊-植物种子
(2, 'SPECIES', 'HABITAT_IN',  3, 'ENTITY', '分类整理'),  -- 树麻雀-人类聚居区
(3, 'SPECIES', 'HABITAT_IN',  2, 'ENTITY', '分类整理'),  -- 金雕-山地森林
(4, 'SPECIES', 'HABITAT_IN',  2, 'ENTITY', '分类整理'),  -- 蒙古栎-山地森林
(1, 'SPECIES', 'BEHAVIOR',    4, 'ENTITY', '分类整理');

-- ---------- 9. 作业区 ----------
INSERT INTO field_work_area (org_id, name, type, habitat, admin_div, center_lng, center_lat, boundary_type, boundary_json, creator_id) VALUES
(1, '北京林业大学校园西校区', '教学测区', '人工林', '北京市海淀区学院路', 116.3456, 40.0123, 'POLYGON',
 '{"coordinates":[[116.3420,40.0100],[116.3500,40.0100],[116.3500,40.0150],[116.3420,40.0150],[116.3420,40.0100]]}', 5),
(1, '百望山南坡固定样地',     '教学测区', '山地森林', '北京市海淀区百望山',  116.2650, 40.0430, 'POLYGON',
 '{"coordinates":[[116.2600,40.0400],[116.2700,40.0400],[116.2700,40.0460],[116.2600,40.0460],[116.2600,40.0400]]}', 5),
(2, '野鸭湖湿地保护区A区',    '野外测区', '湿地', '北京市延庆区野鸭湖',   115.8765, 40.4100, 'POLYGON',
 '{"coordinates":[[115.8700,40.4050],[115.8830,40.4050],[115.8830,40.4150],[115.8700,40.4150],[115.8700,40.4050]]}', 8);

-- ---------- 10. 项目 ----------
INSERT INTO field_project (org_id, name, leader_id, description, start_date, end_date) VALUES
(1, '秋季校园植物多样性调查', 5, '西校区秋季维管束植物普查',   '2025-10-01', '2025-12-15'),
(1, '百望山鸟类季相监测',     5, '百望山南坡鸟类迁徙监测',     '2025-10-01', '2025-12-15'),
(2, '野鸭湖越冬水鸟同步调查', 8, '湿地越冬水鸟计数调查',       '2025-11-01', '2025-12-20');

-- ---------- 11. 任务 ----------
INSERT INTO field_task (project_id, area_id, task_no, name, exec_method, survey_goal, priority, start_time, end_time, leader_id, executor_id, scope_type, plan_version, status) VALUES
(1, 1, 'T-2025-001', '西校区落叶乔木样方调查', 'GROUND', '10种常见乔木样方记录', 2, '2025-11-01 09:00','2025-11-30 18:00', 5, 6, 'FULL_AREA', 1, 'TO_START'),
(2, 2, 'T-2025-002', '百望山南坡雀形目鸟类巡护','GROUND','记录迁徙鸟类种群', 2, '2025-11-05 07:00','2025-12-10 17:00', 5, 7, 'FULL_AREA', 1, 'TO_START'),
(1, 1, 'T-2025-003', '西校区高空影像样线拍摄', 'DRONE', '树冠层航拍，覆盖全校', 3, '2025-11-15 13:00','2025-11-20 17:00', 5, 6, 'FULL_AREA', 1, 'DRAFT'),
(3, 3, 'T-2025-004', '野鸭湖雁形目越冬水鸟计数','GROUND','同步计数，估种群规模', 1, '2025-12-01 08:00','2025-12-05 17:00', 8, 9, 'FULL_AREA', 1, 'TO_START');

-- ---------- 12. 计划样点 ----------
-- 显式写 site_id，避免依赖自增顺序
INSERT INTO field_survey_site (site_id, task_id, parent_id, name, site_type, lng, lat, radius_m, min_photo, required, survey_order) VALUES
( 1, 1, NULL, '走查线1',           'TRANSECT_LINE', NULL,      NULL,       0, 0, 1, 1),
( 2, 1,    1, 'A01-东门入口',       'SAMPLE_POINT',  116.3430,  40.0110,  50, 3, 1, 1),
( 3, 1,    1, 'A02-教学楼主广场',   'SAMPLE_POINT',  116.3465,  40.0120,  50, 3, 1, 2),
( 4, 1,    1, 'A03-校园西南小树林', 'SAMPLE_POINT',  116.3425,  40.0135,  80, 5, 1, 3),
( 5, 2, NULL, '走查线1',           'TRANSECT_LINE', NULL,      NULL,       0, 0, 1, 1),
( 6, 2,    5, 'B01-山脚观测点',     'SAMPLE_POINT',  116.2650,  40.0410,  60, 4, 1, 1),
( 7, 2,    5, 'B02-100m观测点',     'SAMPLE_POINT',  116.2665,  40.0425,  60, 4, 1, 2),
( 8, 4, NULL, '走查线1',           'TRANSECT_LINE', NULL,      NULL,       0, 0, 1, 1),
( 9, 4,    8, 'C01-湖面东侧',       'SAMPLE_POINT',  115.8755,  40.4105, 100, 5, 1, 1),
(10, 4,    8, 'C02-芦苇边缘',       'SAMPLE_POINT',  115.8785,  40.4115, 100, 5, 1, 2);

-- ---------- 13. 观察记录 ----------
INSERT INTO biz_observation (observer_id, org_id, task_id, area_id, site_id, species_id, obs_date, quantity, habitat, behavior, lng, lat, loc_source, loc_precision, description, audit_status) VALUES
(6, 1, 1, 1, 2, 4, '2025-11-02', 1, '校园林荫', '静止', 116.3432, 40.0108, 'GPS', 3.5, '东门入口处蒙古栎1株，高约10m', 1),
(6, 1, 1, 1, 3, 4, '2025-11-02', 2, '校园广场', '静止', 116.3467, 40.0118, 'GPS', 4.1, '主楼广场两侧各1株蒙古栎', 1),
(7, 1, 2, 2, 6, 1, '2025-11-06', 3, '山地针阔混交林', '在树枝上休息', 116.2652, 40.0412, 'GPS', 5.0, '3只喜鹊结伴在树上', 1),
(7, 1, 2, 2, 7, 3, '2025-11-06', 1, '山脊裸岩区', '盘旋高空',     116.2670, 40.0428, 'GPS', 6.0, '远处一只金雕在高空盘旋', 1),
(9, 2, 4, 3, 9, NULL,'2025-12-03', 25, '湖面开阔区', '游泳',       115.8758, 40.4108, 'GPS', 8.2, '一群雁形目水鸟，待专家鉴定种类', 0);

-- ---------- 14. 社区帖子 ----------
INSERT INTO community_post (author_id, category, title, content, status) VALUES
(10, 'NOTE',      '校园里的银杏叶又黄了',   '今天在教学楼前看到几棵银杏叶全黄了，特别漂亮！', 'PUBLISHED'),
(11, 'NOTE',      '百望山鸟类观察笔记 11.06','今天看到了金雕！太激动了！',                     'PUBLISHED'),
(10, 'IDENTIFY_REQUEST','帮我认一下这只鸟','今天在玉渊潭拍到的，请问是什么？',                'PENDING');

INSERT INTO community_comment (post_id, user_id, content) VALUES
(1, 11, '是教学楼前那几棵吧？每年这个时间最美了'),
(2, 3, '百望山能看到金雕实属难得，建议整理一下坐标');

INSERT INTO community_like (post_id, user_id) VALUES (1, 11), (2, 10);

-- ---------- 15. 专家问答 ----------
INSERT INTO expert_question (question_no, asker_id, expert_id, title, background, status, is_public) VALUES
('EQ-2025-0001', 10, 1, '如何提交有效的野外观察记录？', '刚入门，想知道记录一条观察有哪些必填项', 'ANSWERED', 1),
('EQ-2025-0002', 11, 2, '喜鹊和树麻雀叫声怎么区分？',   '经常在校园同时听到两种鸟叫', 'PROCESSING', 0);

INSERT INTO expert_reply (q_id, author_id, content) VALUES
(1, 1, '观察记录建议至少包含：物种ID或暂定名、日期、经纬度、数量，加上照片或音频更易通过审核。坐标建议用WGS84十进制度，保留实测位置和精度。');

-- ---------- 16. 文件 ----------
-- 识别任务通过 file_id 引用，先把文件记录补上，避免引用悬空
INSERT INTO biz_file (file_id, original_name, stored_path, file_type, mime_type, file_size, uploader_id) VALUES
(1, 'demo-plant.jpg', 'classpath:static/media/image/demo1.jpg', 'IMAGE', 'image/jpeg', 204800, 10),
(2, 'demo-bird.jpg',  'classpath:static/media/image/demo2.jpg', 'IMAGE', 'image/jpeg', 180000, 11),
(3, 'demo-bird.wav',  'classpath:static/media/audio/demo3.wav', 'AUDIO', 'audio/wav',  512000, 10);

-- ---------- 17. 识别任务（示例记录，供列表演示） ----------
INSERT INTO identify_task (submitter_id, media_type, sub_type, file_id, invoke_mode, status, started_at, finished_at) VALUES
(10, 'IMAGE', 'PLANT',  1, 'MOCK', 'SUCCESS', NOW(), NOW()),
(11, 'IMAGE', 'ANIMAL', 2, 'MOCK', 'SUCCESS', NOW(), NOW()),
(10, 'AUDIO', 'BIRD_VOICE', 3, 'MOCK', 'SUCCESS', NOW(), NOW());

INSERT INTO identify_result (task_id, species_id, score, rank_num, source) VALUES
(1, 6, 0.92, 1, 'MOCK'),    -- 银杏
(1, 4, 0.45, 2, 'MOCK'),    -- 蒙古栎
(2, 1, 0.88, 1, 'MOCK'),    -- 喜鹊
(3, 2, 0.78, 1, 'MOCK');    -- 树麻雀

-- ---------- 18. 通知 ----------
INSERT INTO sys_notification (receiver_id, target_type, target_id, content) VALUES
(6, 'TASK',  1, '您有一项新任务 T-2025-001 等待接收'),
(7, 'TASK',  2, '您有一项新任务 T-2025-002 等待接收'),
(3, 'QUESTION', 2, '有一个专家问题 EQ-2025-0002 分配给您');
