-- =====================================================================
-- 森知野生动植物识别与知识服务平台  数据库建表脚本
-- 数据库: MySQL 8.x   字符集: utf8mb4
-- 连接账号密码: root / 123456  (按任务书统一要求)
-- =====================================================================

CREATE DATABASE IF NOT EXISTS senzhi_platform
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

USE senzhi_platform;

-- =====================================================================
-- 一、用户与权限
-- =====================================================================

-- 角色表
DROP TABLE IF EXISTS sys_role;
CREATE TABLE sys_role (
  role_id       INT PRIMARY KEY AUTO_INCREMENT,
  role_code     VARCHAR(32)  NOT NULL UNIQUE COMMENT 'SUPER_ADMIN / ADMIN / EXPERT / WORKER / MGR / USER',
  role_name     VARCHAR(64)  NOT NULL,
  description   VARCHAR(255) DEFAULT NULL,
  is_super      TINYINT(1)  NOT NULL DEFAULT 0 COMMENT '是否超级管理员角色',
  created_at    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB COMMENT='系统角色';

-- 用户表
DROP TABLE IF EXISTS sys_user;
CREATE TABLE sys_user (
  user_id       INT PRIMARY KEY AUTO_INCREMENT,
  username      VARCHAR(64)  NOT NULL UNIQUE,
  password_hash VARCHAR(128) NOT NULL COMMENT 'BCrypt 或 MD5+盐',
  salt          VARCHAR(32)  DEFAULT NULL,
  real_name     VARCHAR(64)  NOT NULL,
  email         VARCHAR(128) DEFAULT NULL,
  phone         VARCHAR(32)  DEFAULT NULL,
  avatar_url    VARCHAR(255) DEFAULT NULL,
  bio           VARCHAR(500) DEFAULT NULL,
  status        TINYINT      NOT NULL DEFAULT 1 COMMENT '1启用 0禁用',
  last_login_at DATETIME     DEFAULT NULL,
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB COMMENT='系统用户';

-- 用户角色关联（多对多）
DROP TABLE IF EXISTS sys_user_role;
CREATE TABLE sys_user_role (
  id           INT PRIMARY KEY AUTO_INCREMENT,
  user_id      INT NOT NULL,
  role_id      INT NOT NULL,
  assigned_by  INT DEFAULT NULL COMMENT '授权人user_id',
  assigned_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_user_role (user_id, role_id),
  KEY idx_role (role_id)
) ENGINE=InnoDB COMMENT='用户-角色关联';

-- 单位表
DROP TABLE IF EXISTS org_organization;
CREATE TABLE org_organization (
  org_id       INT PRIMARY KEY AUTO_INCREMENT,
  name         VARCHAR(128) NOT NULL,
  description  VARCHAR(500) DEFAULT NULL,
  contact_name VARCHAR(64)  DEFAULT NULL,
  contact_phone VARCHAR(32) DEFAULT NULL,
  status       TINYINT      NOT NULL DEFAULT 1,
  created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  deleted_flag TINYINT      NOT NULL DEFAULT 0
) ENGINE=InnoDB COMMENT='单位';

-- 单位成员关系
DROP TABLE IF EXISTS org_member;
CREATE TABLE org_member (
  id           INT PRIMARY KEY AUTO_INCREMENT,
  org_id       INT NOT NULL,
  user_id      INT NOT NULL,
  duty         VARCHAR(64)  DEFAULT NULL COMMENT '职责: 管理者/作业人员',
  status       TINYINT      NOT NULL DEFAULT 1,
  joined_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_org_user (org_id, user_id),
  KEY idx_user (user_id)
) ENGINE=InnoDB COMMENT='单位成员';

-- 专家资料表
DROP TABLE IF EXISTS expert_profile;
CREATE TABLE expert_profile (
  expert_id       INT PRIMARY KEY AUTO_INCREMENT,
  user_id         INT NOT NULL UNIQUE,
  field_direction VARCHAR(128) NOT NULL COMMENT '如 植物分类 / 鸟类声学',
  bio             VARCHAR(1000) DEFAULT NULL,
  cert_file_id    INT DEFAULT NULL COMMENT '证明材料文件ID',
  audit_status    TINYINT      NOT NULL DEFAULT 0 COMMENT '0待审核 1通过 2驳回',
  audit_comment   VARCHAR(500) DEFAULT NULL,
  auditor_id      INT DEFAULT NULL,
  audited_at      DATETIME     DEFAULT NULL,
  created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB COMMENT='专家认证资料';

-- =====================================================================
-- 二、物种与分类
-- =====================================================================

-- 生物分类节点（界门纲目科属种）
DROP TABLE IF EXISTS taxon_node;
CREATE TABLE taxon_node (
  taxon_id     INT PRIMARY KEY AUTO_INCREMENT,
  parent_id    INT DEFAULT NULL,
  cn_name      VARCHAR(128) NOT NULL,
  latin_name   VARCHAR(128) DEFAULT NULL,
  rank         VARCHAR(16)  NOT NULL COMMENT 'KINGDOM/PHYLUM/CLASS/ORDER/FAMILY/GENUS/SPECIES',
  category     VARCHAR(16)  NOT NULL COMMENT 'ANIMAL / PLANT',
  source       VARCHAR(255) DEFAULT NULL COMMENT '分类体系来源',
  sort_order   INT          NOT NULL DEFAULT 0,
  has_species  TINYINT      NOT NULL DEFAULT 0 COMMENT '是否为物种叶节点',
  INDEX idx_parent (parent_id),
  INDEX idx_rank (rank)
) ENGINE=InnoDB COMMENT='生物分类节点';

-- 物种档案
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

-- 知识实体（生境类型、食物、行为等）
DROP TABLE IF EXISTS knowledge_entity;
CREATE TABLE knowledge_entity (
  entity_id    INT PRIMARY KEY AUTO_INCREMENT,
  entity_type  VARCHAR(32)  NOT NULL COMMENT 'HABITAT/FOOD/BEHAVIOR/...',
  name         VARCHAR(128) NOT NULL,
  description  VARCHAR(1000) DEFAULT NULL,
  source       VARCHAR(255) DEFAULT NULL,
  UNIQUE KEY uk_type_name (entity_type, name)
) ENGINE=InnoDB COMMENT='知识实体';

-- 知识关系三元组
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

-- 物种收藏
DROP TABLE IF EXISTS biz_favorite;
CREATE TABLE biz_favorite (
  id          INT PRIMARY KEY AUTO_INCREMENT,
  user_id     INT NOT NULL,
  species_id  INT NOT NULL,
  created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_user_species (user_id, species_id)
) ENGINE=InnoDB COMMENT='物种收藏';

-- 物种样本（图像/音频）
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

-- =====================================================================
-- 三、识别任务
-- =====================================================================

-- 识别任务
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

-- 识别结果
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

-- =====================================================================
-- 四、会话与问答
-- =====================================================================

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

-- =====================================================================
-- 五、野外作业 / 单位协作
-- =====================================================================

-- 作业区（测区）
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

-- 作业区分区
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

-- 调查项目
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

-- 样线/样点（走查点/计划点）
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

-- 任务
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

-- 无人机架次记录（扩展功能，先预留）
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

-- 观察记录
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

-- 复核记录（机器/专家分别存）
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

-- =====================================================================
-- 六、专家问答
-- =====================================================================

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

-- =====================================================================
-- 七、社区
-- =====================================================================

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
  auditor_id    INT DEFAULT NULL COMMENT '最近一次审核操作者',
  pending_category VARCHAR(32) DEFAULT NULL COMMENT '待审修改的分类',
  pending_title VARCHAR(255) DEFAULT NULL COMMENT '待审修改的标题',
  pending_content TEXT DEFAULT NULL COMMENT '待审修改的正文，公开内容仍用 content',
  has_pending   TINYINT NOT NULL DEFAULT 0 COMMENT '1=已发布帖子有待审修改',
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

-- =====================================================================
-- 八、文件与附件
-- =====================================================================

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

-- =====================================================================
-- 九、通知与日志
-- =====================================================================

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

