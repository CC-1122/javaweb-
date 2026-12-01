DROP TABLE IF EXISTS taxon_node;
CREATE TABLE taxon_node (
  taxon_id     INT PRIMARY KEY AUTO_INCREMENT,
  parent_id    INT DEFAULT NULL,
  cn_name      VARCHAR(128) NOT NULL,
  latin_name   VARCHAR(128) DEFAULT NULL,
  `rank`         VARCHAR(16)  NOT NULL COMMENT 'KINGDOM/PHYLUM/CLASS/ORDER/FAMILY/GENUS/SPECIES',
  category     VARCHAR(16)  NOT NULL COMMENT 'ANIMAL / PLANT',
  source       VARCHAR(255) DEFAULT NULL COMMENT '分类体系来源',
  sort_order   INT          NOT NULL DEFAULT 0,
  has_species  TINYINT      NOT NULL DEFAULT 0 COMMENT '是否为物种叶节点',
  INDEX idx_parent (parent_id),
  INDEX idx_rank (`rank`)
) ENGINE=InnoDB COMMENT='生物分类节点';

DROP TABLE IF EXISTS biz_species;
CREATE TABLE biz_species (
  species_id   INT PRIMARY KEY AUTO_INCREMENT,
  taxon_id     INT NOT NULL COMMENT '对应分类叶节点',
  cn_name      VARCHAR(128) NOT NULL,
  latin_name   VARCHAR(128) DEFAULT NULL,
  category     VARCHAR(16)  NOT NULL COMMENT 'ANIMAL / PLANT',
  habitat      VARCHAR(500) DEFAULT NULL COMMENT '生境',
  morphology   TEXT         DEFAULT NULL COMMENT '形态特征',
  description  TEXT         DEFAULT NULL COMMENT '简介',
  protection   VARCHAR(64)  DEFAULT NULL COMMENT '保护等级',
  source       VARCHAR(255) DEFAULT NULL COMMENT '资料来源',
  cover_url    VARCHAR(255) DEFAULT NULL,
  audit_status TINYINT      NOT NULL DEFAULT 1 COMMENT '1已通过',
  maintainer_id INT        DEFAULT NULL,
  deleted_flag TINYINT      NOT NULL DEFAULT 0,
  created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_taxon (taxon_id),
  INDEX idx_name (cn_name),
  INDEX idx_category (category)
) ENGINE=InnoDB COMMENT='物种档案';

DROP TABLE IF EXISTS knowledge_entity;
CREATE TABLE knowledge_entity (
  entity_id    INT PRIMARY KEY AUTO_INCREMENT,
  entity_type  VARCHAR(32)  NOT NULL COMMENT 'HABITAT/FOOD/BEHAVIOR/...',
  name         VARCHAR(128) NOT NULL,
  description  VARCHAR(1000) DEFAULT NULL,
  source       VARCHAR(255) DEFAULT NULL,
  UNIQUE KEY uk_type_name (entity_type, name)
) ENGINE=InnoDB COMMENT='知识实体';

DROP TABLE IF EXISTS knowledge_relation;
CREATE TABLE knowledge_relation (
  relation_id  INT PRIMARY KEY AUTO_INCREMENT,
  subject_id   INT NOT NULL,
  subject_type VARCHAR(32) NOT NULL COMMENT 'SPECIES / ENTITY',
  relation_type VARCHAR(64) NOT NULL COMMENT '如 HABITAT_IN / EATS / OBSERVED_IN',
  object_id    INT NOT NULL,
  object_type  VARCHAR(32) NOT NULL,
  source       VARCHAR(255) DEFAULT NULL,
  audit_status TINYINT NOT NULL DEFAULT 1,
  created_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_subject (subject_id, subject_type),
  INDEX idx_object (object_id, object_type)
) ENGINE=InnoDB COMMENT='知识关系三元组';

DROP TABLE IF EXISTS biz_favorite;
CREATE TABLE biz_favorite (
  id          INT PRIMARY KEY AUTO_INCREMENT,
  user_id     INT NOT NULL,
  species_id  INT NOT NULL,
  created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_user_species (user_id, species_id)
) ENGINE=InnoDB COMMENT='物种收藏';

DROP TABLE IF EXISTS biz_sample;
CREATE TABLE biz_sample (
  sample_id    INT PRIMARY KEY AUTO_INCREMENT,
  file_id      INT NOT NULL UNIQUE COMMENT '关联文件表',
  species_id   INT DEFAULT NULL COMMENT '可空：未鉴定样本',
  media_type   VARCHAR(16) NOT NULL COMMENT 'IMAGE / AUDIO',
  source_obs_id INT DEFAULT NULL COMMENT '来源观察记录',
  work_area_id INT DEFAULT NULL,
  collected_at DATETIME DEFAULT NULL,
  org_id       INT DEFAULT NULL,
  creator_id   INT NOT NULL,
  audit_status TINYINT NOT NULL DEFAULT 1,
  deleted_flag TINYINT NOT NULL DEFAULT 0,
  created_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_species (species_id),
  INDEX idx_creator (creator_id),
  INDEX idx_work_area (work_area_id)
) ENGINE=InnoDB COMMENT='物种样本';

DROP TABLE IF EXISTS identify_task;
CREATE TABLE identify_task (
  task_id       INT PRIMARY KEY AUTO_INCREMENT,
  submitter_id  INT NOT NULL,
  media_type    VARCHAR(16) NOT NULL COMMENT 'IMAGE / AUDIO',
  sub_type      VARCHAR(32) NOT NULL COMMENT 'PLANT / ANIMAL / INDIVIDUAL / DRONE_COUNT / BIRD_VOICE',
  file_id       INT NOT NULL,
  invoke_mode   VARCHAR(16) NOT NULL DEFAULT 'MOCK' COMMENT 'MOCK / API',
  status        VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/PROCESSING/SUCCESS/FAILED',
  started_at    DATETIME DEFAULT NULL,
  finished_at   DATETIME DEFAULT NULL,
  error_msg     VARCHAR(500) DEFAULT NULL,
  created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_submitter (submitter_id),
  INDEX idx_status (status)
) ENGINE=InnoDB COMMENT='识别任务';

DROP TABLE IF EXISTS identify_result;
CREATE TABLE identify_result (
  result_id     INT PRIMARY KEY AUTO_INCREMENT,
  task_id       INT NOT NULL,
  species_id    INT DEFAULT NULL,
  individual_id VARCHAR(64) DEFAULT NULL COMMENT '个体编号/计数结果',
  score         DECIMAL(5,4) DEFAULT NULL,
  rank_num      INT NOT NULL DEFAULT 1,
  annot_json    TEXT DEFAULT NULL COMMENT '计数目标框坐标等',
  source        VARCHAR(64) NOT NULL DEFAULT 'MOCK',
  created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_task (task_id),
  INDEX idx_species (species_id)
) ENGINE=InnoDB COMMENT='识别结果';

DROP TABLE IF EXISTS chat_session;
CREATE TABLE chat_session (
  session_id  INT PRIMARY KEY AUTO_INCREMENT,
  user_id     INT NOT NULL,
  title       VARCHAR(255) DEFAULT NULL,
  created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_user (user_id)
) ENGINE=InnoDB COMMENT='问答会话';

DROP TABLE IF EXISTS chat_message;
CREATE TABLE chat_message (
  msg_id       INT PRIMARY KEY AUTO_INCREMENT,
  session_id   INT NOT NULL,
  msg_type     VARCHAR(16) NOT NULL COMMENT 'USER / ASSISTANT',
  content      TEXT NOT NULL,
  answer_mode  VARCHAR(16) DEFAULT NULL COMMENT 'MOCK / KB / LLM',
  created_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_session (session_id)
) ENGINE=InnoDB COMMENT='会话消息';

DROP TABLE IF EXISTS answer_reference;
CREATE TABLE answer_reference (
  ref_id       INT PRIMARY KEY AUTO_INCREMENT,
  msg_id       INT NOT NULL,
  ref_type     VARCHAR(32) NOT NULL COMMENT 'SPECIES / KNOWLEDGE / ARTICLE',
  ref_id_value INT NOT NULL,
  note         VARCHAR(255) DEFAULT NULL,
  INDEX idx_msg (msg_id)
) ENGINE=InnoDB COMMENT='回答引用';

DROP TABLE IF EXISTS field_work_area;
CREATE TABLE field_work_area (
  area_id       INT PRIMARY KEY AUTO_INCREMENT,
  org_id        INT NOT NULL,
  name          VARCHAR(128) NOT NULL,
  type          VARCHAR(32) DEFAULT NULL,
  habitat       VARCHAR(128) DEFAULT NULL COMMENT '生境类型',
  admin_div     VARCHAR(255) DEFAULT NULL COMMENT '行政区划',
  center_lng    DECIMAL(11,8) DEFAULT NULL,
  center_lat    DECIMAL(10,8) DEFAULT NULL,
  boundary_type VARCHAR(16) NOT NULL DEFAULT 'POLYGON' COMMENT 'POLYGON / CIRCLE / RECT',
  boundary_json TEXT DEFAULT NULL COMMENT '顶点数组或圆心+半径',
  version_no    INT NOT NULL DEFAULT 1,
  status        TINYINT NOT NULL DEFAULT 1,
  creator_id    INT NOT NULL,
  deleted_flag  TINYINT NOT NULL DEFAULT 0,
  created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_org (org_id)
) ENGINE=InnoDB COMMENT='作业区';

DROP TABLE IF EXISTS field_sub_area;
CREATE TABLE field_sub_area (
  sub_area_id   INT PRIMARY KEY AUTO_INCREMENT,
  area_id       INT NOT NULL,
  name          VARCHAR(128) NOT NULL,
  boundary_json TEXT NOT NULL,
  version_no    INT NOT NULL DEFAULT 1,
  status        TINYINT NOT NULL DEFAULT 1,
  created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_area (area_id)
) ENGINE=InnoDB COMMENT='作业区分区';

DROP TABLE IF EXISTS field_project;
CREATE TABLE field_project (
  project_id   INT PRIMARY KEY AUTO_INCREMENT,
  org_id       INT NOT NULL,
  name         VARCHAR(128) NOT NULL,
  leader_id    INT DEFAULT NULL,
  description  VARCHAR(1000) DEFAULT NULL,
  start_date   DATE DEFAULT NULL,
  end_date     DATE DEFAULT NULL,
  status       TINYINT NOT NULL DEFAULT 1,
  created_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_org (org_id)
) ENGINE=InnoDB COMMENT='调查项目';

DROP TABLE IF EXISTS field_survey_site;
CREATE TABLE field_survey_site (
  site_id      INT PRIMARY KEY AUTO_INCREMENT,
  task_id      INT NOT NULL,
  parent_id    INT DEFAULT NULL COMMENT '样线ID(样点的父)',
  name         VARCHAR(128) NOT NULL,
  site_type    VARCHAR(16) NOT NULL COMMENT 'TRANSECT_LINE / SAMPLE_POINT / TAKEOFF',
  lng          DECIMAL(11,8) DEFAULT NULL,
  lat          DECIMAL(10,8) DEFAULT NULL,
  radius_m     INT DEFAULT 30 COMMENT '到达半径',
  min_photo    INT NOT NULL DEFAULT 1,
  required     TINYINT NOT NULL DEFAULT 1 COMMENT '是否必到',
  survey_order INT NOT NULL DEFAULT 0,
  note         VARCHAR(500) DEFAULT NULL,
  INDEX idx_task (task_id)
) ENGINE=InnoDB COMMENT='样线与样点';

DROP TABLE IF EXISTS field_task;
CREATE TABLE field_task (
  task_id       INT PRIMARY KEY AUTO_INCREMENT,
  project_id    INT NOT NULL,
  area_id       INT NOT NULL,
  sub_area_id   INT DEFAULT NULL,
  task_no       VARCHAR(32) NOT NULL UNIQUE,
  name          VARCHAR(128) NOT NULL,
  exec_method   VARCHAR(16) NOT NULL COMMENT 'GROUND / DRONE',
  target_id     INT DEFAULT NULL COMMENT '目标物种ID或NULL=待鉴定',
  survey_goal   VARCHAR(500) DEFAULT NULL,
  priority      TINYINT NOT NULL DEFAULT 2 COMMENT '1高 2中 3低',
  start_time    DATETIME DEFAULT NULL,
  end_time      DATETIME DEFAULT NULL,
  leader_id     INT DEFAULT NULL,
  executor_id   INT DEFAULT NULL,
  scope_type    VARCHAR(16) NOT NULL DEFAULT 'FULL_AREA' COMMENT 'FULL_AREA / SUB_AREA / CUSTOM',
  scope_json    TEXT DEFAULT NULL COMMENT '自定义边界',
  plan_version  INT NOT NULL DEFAULT 1,
  material_req  VARCHAR(500) DEFAULT NULL,
  status        VARCHAR(24) NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT/TO_ACCEPT/TO_START/IN_PROGRESS/TO_ACCEPTANCE/NEED_FIX/COMPLETED/CANCELLED',
  cancel_reason VARCHAR(500) DEFAULT NULL,
  deleted_flag  TINYINT NOT NULL DEFAULT 0,
  created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_project (project_id),
  INDEX idx_area (area_id),
  INDEX idx_executor (executor_id),
  INDEX idx_status (status)
) ENGINE=InnoDB COMMENT='野外调查任务';

DROP TABLE IF EXISTS field_drone_flight;
CREATE TABLE field_drone_flight (
  flight_id     INT PRIMARY KEY AUTO_INCREMENT,
  task_id       INT NOT NULL,
  flight_no     VARCHAR(32) NOT NULL,
  operator_id   INT NOT NULL,
  started_at    DATETIME DEFAULT NULL,
  ended_at      DATETIME DEFAULT NULL,
  note          VARCHAR(1000) DEFAULT NULL,
  anomaly       VARCHAR(500) DEFAULT NULL,
  created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_task (task_id)
) ENGINE=InnoDB COMMENT='无人机架次记录';

DROP TABLE IF EXISTS biz_observation;
CREATE TABLE biz_observation (
  obs_id        INT PRIMARY KEY AUTO_INCREMENT,
  observer_id   INT NOT NULL,
  org_id        INT DEFAULT NULL,
  task_id       INT DEFAULT NULL,
  area_id       INT DEFAULT NULL,
  sub_area_id   INT DEFAULT NULL,
  site_id       INT DEFAULT NULL COMMENT '走查点',
  species_id    INT DEFAULT NULL COMMENT '可空(待鉴定)',
  tentative_name VARCHAR(128) DEFAULT NULL COMMENT '暂定名',
  obs_date      DATE NOT NULL,
  quantity      INT DEFAULT NULL,
  habitat       VARCHAR(255) DEFAULT NULL,
  behavior      VARCHAR(500) DEFAULT NULL,
  lng           DECIMAL(11,8) DEFAULT NULL COMMENT '实测坐标',
  lat           DECIMAL(10,8) DEFAULT NULL,
  loc_source    VARCHAR(16) DEFAULT 'MANUAL' COMMENT 'GPS / MAP / MANUAL / MOCK',
  loc_precision DECIMAL(8,2) DEFAULT NULL,
  description   TEXT DEFAULT NULL,
  public_scope  VARCHAR(16) DEFAULT 'PRIVATE' COMMENT 'PRIVATE / ORG / PUBLIC',
  audit_status  TINYINT NOT NULL DEFAULT 1,
  deleted_flag  TINYINT NOT NULL DEFAULT 0,
  created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_observer (observer_id),
  INDEX idx_task (task_id),
  INDEX idx_species (species_id),
  INDEX idx_area (area_id)
) ENGINE=InnoDB COMMENT='观察记录';

DROP TABLE IF EXISTS biz_verification;
CREATE TABLE biz_verification (
  verify_id     INT PRIMARY KEY AUTO_INCREMENT,
  target_type   VARCHAR(16) NOT NULL COMMENT 'IDENTIFY / OBSERVATION',
  target_id     INT NOT NULL,
  verifier_id   INT NOT NULL COMMENT '专家user_id',
  conclusion    VARCHAR(24) NOT NULL COMMENT 'CONFIRM / NEED_MORE / UNCERTAIN',
  opinion       VARCHAR(1000) DEFAULT NULL,
  created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_target (target_type, target_id)
) ENGINE=InnoDB COMMENT='专家复核';

DROP TABLE IF EXISTS expert_question;
CREATE TABLE expert_question (
  q_id          INT PRIMARY KEY AUTO_INCREMENT,
  question_no   VARCHAR(32) NOT NULL UNIQUE,
  asker_id      INT NOT NULL,
  expert_id     INT DEFAULT NULL,
  title         VARCHAR(255) NOT NULL,
  background    TEXT DEFAULT NULL,
  status        VARCHAR(24) NOT NULL DEFAULT 'PENDING_ASSIGN' COMMENT 'PENDING_ASSIGN / TO_ACCEPT / PROCESSING / NEED_SUPPLY / ANSWERED / CLOSED',
  is_public     TINYINT NOT NULL DEFAULT 0,
  assigned_at   DATETIME DEFAULT NULL,
  closed_at     DATETIME DEFAULT NULL,
  created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_asker (asker_id),
  INDEX idx_expert (expert_id),
  INDEX idx_status (status)
) ENGINE=InnoDB COMMENT='专家问题';

DROP TABLE IF EXISTS expert_reply;
CREATE TABLE expert_reply (
  reply_id      INT PRIMARY KEY AUTO_INCREMENT,
  q_id          INT NOT NULL,
  author_id     INT NOT NULL,
  content       TEXT NOT NULL,
  created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_q (q_id)
) ENGINE=InnoDB COMMENT='专家答复';

DROP TABLE IF EXISTS community_post;
CREATE TABLE community_post (
  post_id       INT PRIMARY KEY AUTO_INCREMENT,
  author_id     INT NOT NULL,
  category      VARCHAR(32) NOT NULL COMMENT 'NOTE / SCIENCE / IDENTIFY_REQUEST',
  title         VARCHAR(255) NOT NULL,
  content       TEXT NOT NULL,
  obs_id        INT DEFAULT NULL COMMENT '关联观察',
  status        VARCHAR(16) NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT / PENDING / PUBLISHED / REJECTED / OFFLINE',
  audit_comment VARCHAR(500) DEFAULT NULL,
  published_at  DATETIME DEFAULT NULL,
  created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_author (author_id),
  INDEX idx_status (status)
) ENGINE=InnoDB COMMENT='社区帖子';

DROP TABLE IF EXISTS community_comment;
CREATE TABLE community_comment (
  comment_id    INT PRIMARY KEY AUTO_INCREMENT,
  post_id       INT NOT NULL,
  user_id       INT NOT NULL,
  content       VARCHAR(1000) NOT NULL,
  status        TINYINT NOT NULL DEFAULT 1,
  created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_post (post_id)
) ENGINE=InnoDB COMMENT='社区评论';

DROP TABLE IF EXISTS community_like;
CREATE TABLE community_like (
  id          INT PRIMARY KEY AUTO_INCREMENT,
  post_id     INT NOT NULL,
  user_id     INT NOT NULL,
  created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_post_user (post_id, user_id)
) ENGINE=InnoDB COMMENT='点赞';

DROP TABLE IF EXISTS community_report;
CREATE TABLE community_report (
  report_id    INT PRIMARY KEY AUTO_INCREMENT,
  target_type  VARCHAR(16) NOT NULL COMMENT 'POST / COMMENT',
  target_id    INT NOT NULL,
  reporter_id  INT NOT NULL,
  reason       VARCHAR(500) NOT NULL,
  status       TINYINT NOT NULL DEFAULT 0 COMMENT '0处理中 1已处理',
  handler_id   INT DEFAULT NULL,
  handle_result VARCHAR(500) DEFAULT NULL,
  handled_at   DATETIME DEFAULT NULL,
  created_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB COMMENT='内容举报';

DROP TABLE IF EXISTS biz_file;
CREATE TABLE biz_file (
  file_id       INT PRIMARY KEY AUTO_INCREMENT,
  original_name VARCHAR(255) NOT NULL,
  stored_path   VARCHAR(500) NOT NULL,
  file_type     VARCHAR(32) NOT NULL COMMENT 'IMAGE / AUDIO / DOC / OTHER',
  mime_type     VARCHAR(128) DEFAULT NULL,
  file_size     BIGINT NOT NULL DEFAULT 0,
  uploader_id   INT NOT NULL,
  created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB COMMENT='文件存储';

DROP TABLE IF EXISTS biz_file_relation;
CREATE TABLE biz_file_relation (
  id            INT PRIMARY KEY AUTO_INCREMENT,
  file_id       INT NOT NULL,
  target_type   VARCHAR(32) NOT NULL,
  target_id     INT NOT NULL,
  purpose       VARCHAR(32) DEFAULT NULL COMMENT '如 COVER / ATTACH / SPECS',
  INDEX idx_file (file_id),
  INDEX idx_target (target_type, target_id)
) ENGINE=InnoDB COMMENT='文件关联';

DROP TABLE IF EXISTS sys_notification;
CREATE TABLE sys_notification (
  notif_id      INT PRIMARY KEY AUTO_INCREMENT,
  receiver_id   INT NOT NULL,
  target_type   VARCHAR(32) DEFAULT NULL,
  target_id     INT DEFAULT NULL,
  content       VARCHAR(500) NOT NULL,
  is_read       TINYINT NOT NULL DEFAULT 0,
  created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_receiver (receiver_id, is_read)
) ENGINE=InnoDB COMMENT='系统通知';

DROP TABLE IF EXISTS sys_operation_log;
CREATE TABLE sys_operation_log (
  log_id        BIGINT PRIMARY KEY AUTO_INCREMENT,
  operator_id   INT DEFAULT NULL,
  identity_id   INT DEFAULT NULL COMMENT '实际执行身份ID(区别于登录账号)',
  operation     VARCHAR(64) NOT NULL,
  target_type   VARCHAR(32) DEFAULT NULL,
  target_id     INT DEFAULT NULL,
  detail        VARCHAR(2000) DEFAULT NULL,
  result        VARCHAR(16) NOT NULL DEFAULT 'SUCCESS',
  fail_reason   VARCHAR(500) DEFAULT NULL,
  created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_op (operator_id),
  INDEX idx_time (created_at),
  INDEX idx_target (target_type, target_id)
) ENGINE=InnoDB COMMENT='操作日志';

DROP TABLE IF EXISTS sys_biz_history;
CREATE TABLE sys_biz_history (
  history_id    BIGINT PRIMARY KEY AUTO_INCREMENT,
  target_type   VARCHAR(32) NOT NULL,
  target_id     INT NOT NULL,
  old_status    VARCHAR(32) DEFAULT NULL,
  new_status    VARCHAR(32) DEFAULT NULL,
  operator_id   INT DEFAULT NULL,
  identity_id   INT DEFAULT NULL,
  reason        VARCHAR(500) DEFAULT NULL,
  created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_target (target_type, target_id)
) ENGINE=InnoDB COMMENT='业务状态变更历史';

INSERT INTO taxon_node (parent_id, cn_name, latin_name, `rank`, category, sort_order) VALUES
(NULL, '动物界', 'Animalia',       'KINGDOM', 'ANIMAL', 1),
(1,   '脊椎动物门', 'Chordata',   'PHYLUM',  'ANIMAL', 1),
(2,   '鸟纲',    'Aves',          'CLASS',   'ANIMAL', 1),
(2,   '哺乳纲',  'Mammalia',      'CLASS',   'ANIMAL', 2),
(3,   '雀形目',  'Passeriformes', 'ORDER',   'ANIMAL', 1),
(3,   '隼形目',  'Falconiformes', 'ORDER',   'ANIMAL', 2),
(5,   '鸦科',    'Corvidae',      'FAMILY',  'ANIMAL', 1),
(5,   '麻雀科',  'Passeridae',    'FAMILY',  'ANIMAL', 2),
(8,   '鸦属',    'Corvus',        'GENUS',   'ANIMAL', 1),
(9,   '麻雀属',  'Passer',        'GENUS',   'ANIMAL', 1),
(11,  '喜鹊',    'Pica pica',     'SPECIES', 'ANIMAL', 1),
(12,  '树麻雀',  'Passer montanus','SPECIES','ANIMAL', 1),
(7,   '金雕',    'Aquila chrysaetos','SPECIES','ANIMAL',1);
INSERT INTO taxon_node (parent_id, cn_name, latin_name, `rank`, category, sort_order) VALUES
(NULL, '植物界', 'Plantae',        'KINGDOM', 'PLANT', 2),
(@bird_root + 1, '被子植物门', 'Angiosperms', 'PHYLUM', 'PLANT', 1),
(@bird_root + 2, '双子叶纲', 'Magnoliopsida', 'CLASS', 'PLANT', 1),
(@bird_root + 3, '壳斗目',  'Fagales',        'ORDER',  'PLANT', 1),
(@bird_root + 4, '壳斗科',  'Fagaceae',       'FAMILY', 'PLANT', 1),
(@bird_root + 5, '栎属',    'Quercus',        'GENUS',  'PLANT', 1),
(@bird_root + 6, '蒙古栎',  'Quercus mongolica','SPECIES','PLANT',1),
(@bird_root + 4, '桑科',    'Moraceae',       'FAMILY', 'PLANT', 2),
(@bird_root + 9, '榕属',    'Ficus',          'GENUS',  'PLANT', 1),
(@bird_root + 10, '构树',   'Broussonetia papyrifera','SPECIES','PLANT',1),
(@bird_root + 3, '银杏纲', 'Ginkgoopsida',   'CLASS',  'PLANT', 2),
(@bird_root + 12, '银杏目','Ginkgoales',     'ORDER',  'PLANT', 1),
(@bird_root + 13, '银杏科','Ginkgoaceae',    'FAMILY', 'PLANT', 1),
(@bird_root + 14, '银杏属','Ginkgo',         'GENUS',  'PLANT', 1),
(@bird_root + 15, '银杏',  'Ginkgo biloba',  'SPECIES','PLANT', 1);
INSERT INTO biz_species (taxon_id, cn_name, latin_name, category, habitat, morphology, description, protection, source, maintainer_id) VALUES
(11, '喜鹊',     'Pica pica',       'ANIMAL', '城市公园、农田', '头黑肩白尾长',     '常见鸦科鸟类，适应性强', '无危',   '中国鸟类志', 3),
(12, '树麻雀',   'Passer montanus',  'ANIMAL', '人类聚居区',     '体型小，褐灰色',   '最常见的城市鸟类',       '无危',   '中国鸟类志', 3),
(13, '金雕',     'Aquila chrysaetos','ANIMAL', '山地草原',       '大型猛禽，暗褐色', '国家一级保护动物',       '一级保护', 'IUCN红色名录', 4),
(19, '蒙古栎',   'Quercus mongolica','PLANT', '山地森林',       '落叶乔木，叶倒卵形','华北主要阔叶树种',       '无危',   '中国植物志', 3),
(21, '构树',     'Broussonetia papyrifera','PLANT', '路旁沟边','树皮灰白色，叶常裂','适应性强的常见树种',     '无危',   '中国植物志', 3),
(27, '银杏',     'Ginkgo biloba',    'PLANT', '栽培/野生',      '银杏叶扇形独特',   '活化石，孑遗植物',       '濒危',   'IUCN红色名录', 3);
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
INSERT INTO field_work_area (org_id, name, type, habitat, admin_div, center_lng, center_lat, boundary_type, boundary_json, creator_id) VALUES
(1, '北京林业大学校园西校区', '教学测区', '人工林', '北京市海淀区学院路', 116.3456, 40.0123, 'POLYGON',
 '{"coordinates":[[116.3420,40.0100],[116.3500,40.0100],[116.3500,40.0150],[116.3420,40.0150],[116.3420,40.0100]]}', 5),
(1, '百望山南坡固定样地',     '教学测区', '山地森林', '北京市海淀区百望山',  116.2650, 40.0430, 'POLYGON',
 '{"coordinates":[[116.2600,40.0400],[116.2700,40.0400],[116.2700,40.0460],[116.2600,40.0460],[116.2600,40.0400]]}', 5),
(2, '野鸭湖湿地保护区A区',    '野外测区', '湿地', '北京市延庆区野鸭湖',   115.8765, 40.4100, 'POLYGON',
 '{"coordinates":[[115.8700,40.4050],[115.8830,40.4050],[115.8830,40.4150],[115.8700,40.4150],[115.8700,40.4050]]}', 8);
INSERT INTO field_project (org_id, name, leader_id, description, start_date, end_date) VALUES
(1, '秋季校园植物多样性调查', 5, '西校区秋季维管束植物普查',   '2025-10-01', '2025-12-15'),
(1, '百望山鸟类季相监测',     5, '百望山南坡鸟类迁徙监测',     '2025-10-01', '2025-12-15'),
(2, '野鸭湖越冬水鸟同步调查', 8, '湿地越冬水鸟计数调查',       '2025-11-01', '2025-12-20');
INSERT INTO field_task (project_id, area_id, task_no, name, exec_method, survey_goal, priority, start_time, end_time, leader_id, executor_id, scope_type, plan_version, status) VALUES
(1, 1, 'T-2025-001', '西校区落叶乔木样方调查', 'GROUND', '10种常见乔木样方记录', 2, '2025-11-01 09:00','2025-11-30 18:00', 5, 6, 'FULL_AREA', 1, 'TO_START'),
(2, 2, 'T-2025-002', '百望山南坡雀形目鸟类巡护','GROUND','记录迁徙鸟类种群', 2, '2025-11-05 07:00','2025-12-10 17:00', 5, 7, 'FULL_AREA', 1, 'TO_START'),
(1, 1, 'T-2025-003', '西校区高空影像样线拍摄', 'DRONE', '树冠层航拍，覆盖全校', 3, '2025-11-15 13:00','2025-11-20 17:00', 5, 6, 'FULL_AREA', 1, 'DRAFT'),
(3, 3, 'T-2025-004', '野鸭湖雁形目越冬水鸟计数','GROUND','同步计数，估种群规模', 1, '2025-12-01 08:00','2025-12-05 17:00', 8, 9, 'FULL_AREA', 1, 'TO_START');
INSERT INTO field_survey_site (task_id, parent_id, name, site_type, lng, lat, radius_m, min_photo, required, survey_order) VALUES
(1, NULL, '走查线1', 'TRANSECT_LINE', NULL, NULL, 0, 0, 1, 1),
(1, 1,   'A01-东门入口', 'SAMPLE_POINT', 116.3430, 40.0110, 50, 3, 1, 1),
(1, 1,   'A02-教学楼主广场', 'SAMPLE_POINT', 116.3465, 40.0120, 50, 3, 1, 2),
(1, 1,   'A03-校园西南小树林', 'SAMPLE_POINT', 116.3425, 40.0135, 80, 5, 1, 3),
(2, NULL, '走查线1', 'TRANSECT_LINE', NULL, NULL, 0, 0, 1, 1),
(2, 5,   'B01-山脚观测点', 'SAMPLE_POINT', 116.2650, 40.0410, 60, 4, 1, 1),
(2, 5,   'B02-100m观测点', 'SAMPLE_POINT', 116.2665, 40.0425, 60, 4, 1, 2),
(4, NULL, '走查线1', 'TRANSECT_LINE', NULL, NULL, 0, 0, 1, 1),
(4, 8,   'C01-湖面东侧', 'SAMPLE_POINT', 115.8755, 40.4105, 100, 5, 1, 1),
(4, 8,   'C02-芦苇边缘', 'SAMPLE_POINT', 115.8785, 40.4115, 100, 5, 1, 2);
INSERT INTO biz_observation (observer_id, org_id, task_id, area_id, site_id, species_id, obs_date, quantity, habitat, behavior, lng, lat, loc_source, loc_precision, description, audit_status) VALUES
(6, 1, 1, 1, 2, 4, '2025-11-02', 1, '校园林荫', '静止', 116.3432, 40.0108, 'GPS', 3.5, '东门入口处蒙古栎1株，高约10m', 1),
(6, 1, 1, 1, 3, 4, '2025-11-02', 2, '校园广场', '静止', 116.3467, 40.0118, 'GPS', 4.1, '主楼广场两侧各1株蒙古栎', 1),
(7, 1, 2, 2, 6, 1, '2025-11-06', 3, '山地针阔混交林', '在树枝上休息', 116.2652, 40.0412, 'GPS', 5.0, '3只喜鹊结伴在树上', 1),
(7, 1, 2, 2, 7, 13,'2025-11-06', 1, '山脊裸岩区', '盘旋高空',     116.2670, 40.0428, 'GPS', 6.0, '远处一只金雕在高空盘旋', 1),
(9, 2, 4, 3, 9, NULL,'2025-12-03', 25, '湖面开阔区', '游泳',       115.8758, 40.4108, 'GPS', 8.2, '一群雁形目水鸟，待专家鉴定种类', 0);
INSERT INTO community_post (author_id, category, title, content, status) VALUES
(10, 'NOTE',      '校园里的银杏叶又黄了',   '今天在教学楼前看到几棵银杏叶全黄了，特别漂亮！', 'PUBLISHED'),
(11, 'NOTE',      '百望山鸟类观察笔记 11.06','今天看到了金雕！太激动了！',                     'PUBLISHED'),
(10, 'IDENTIFY_REQUEST','帮我认一下这只鸟','今天在玉渊潭拍到的，请问是什么？',                'PENDING');
INSERT INTO community_comment (post_id, user_id, content) VALUES
(1, 11, '是教学楼前那几棵吧？每年这个时间最美了'),
(2, 3, '百望山能看到金雕实属难得，建议整理一下坐标');
INSERT INTO community_like (post_id, user_id) VALUES (1, 11), (2, 10);
INSERT INTO expert_question (question_no, asker_id, expert_id, title, background, status) VALUES
('EQ-2025-0001', 10, 3, '如何提交有效的野外观察记录？', '刚入门，想知道记录一条观察有哪些必填项', 'ANSWERED'),
('EQ-2025-0002', 11, 4, '喜鹊和树麻雀叫声怎么区分？',   '经常在校园同时听到两种鸟叫', 'PROCESSING');
INSERT INTO expert_reply (q_id, author_id, content) VALUES
(1, 3, '观察记录建议至少包含：物种ID或暂定名、日期、经纬度、数量，加上照片或音频更易通过审核。坐标建议用WGS84十进制度，保留实测位置和精度。');
INSERT INTO identify_task (submitter_id, media_type, sub_type, file_id, invoke_mode, status, started_at, finished_at) VALUES
(10, 'IMAGE', 'PLANT',  1, 'MOCK', 'SUCCESS', NOW(), NOW()),
(11, 'IMAGE', 'ANIMAL', 2, 'MOCK', 'SUCCESS', NOW(), NOW()),
(10, 'AUDIO', 'BIRD_VOICE', 3, 'MOCK', 'SUCCESS', NOW(), NOW());
INSERT INTO identify_result (task_id, species_id, score, rank_num, source) VALUES
(1, 6, 0.92, 1, 'MOCK'),    -- 银杏
(1, 4, 0.45, 2, 'MOCK'),    -- 蒙古栎
(2, 1, 0.88, 1, 'MOCK'),    -- 喜鹊
(3, 2, 0.78, 1, 'MOCK');
