-- =====================================================================
-- 7 号模块：调查任务与成果验收 —— 补充表
-- 依赖：sql/schema.sql 中的 field_task / field_survey_site / field_work_area
-- 说明：脚本可重复执行（IF NOT EXISTS），不会清除已有数据
-- =====================================================================

USE senzhi_platform;

-- 任务计划快照（发布时锁定作业区边界、材料要求和计划点）
CREATE TABLE IF NOT EXISTS field_task_plan_snapshot (
  snapshot_id           INT PRIMARY KEY AUTO_INCREMENT,
  task_id               INT NOT NULL,
  plan_version          INT NOT NULL COMMENT '任务计划版本号',
  area_id               INT NOT NULL,
  sub_area_id           INT DEFAULT NULL,
  boundary_type         VARCHAR(16) DEFAULT 'POLYGON' COMMENT '作业区边界类型 POLYGON/CIRCLE/RECT',
  boundary_json         JSON DEFAULT NULL COMMENT '发布时锁定的作业区边界',
  sub_area_boundary_json JSON DEFAULT NULL COMMENT '发布时锁定的分区边界',
  center_lng            DECIMAL(11,8) DEFAULT NULL,
  center_lat            DECIMAL(10,8) DEFAULT NULL,
  scope_type            VARCHAR(16) DEFAULT 'FULL_AREA' COMMENT 'FULL_AREA/SUB_AREA/CUSTOM',
  scope_json            JSON DEFAULT NULL COMMENT '自定义边界',
  exec_method           VARCHAR(16) NOT NULL COMMENT 'GROUND/DRONE',
  survey_goal           VARCHAR(500) DEFAULT NULL,
  material_req          VARCHAR(500) DEFAULT NULL,
  point_count           INT NOT NULL DEFAULT 0 COMMENT '锁定的计划点数量',
  published_by          INT NOT NULL,
  published_at          DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_task_version (task_id, plan_version),
  INDEX idx_area (area_id),
  INDEX idx_published (published_at)
) ENGINE=InnoDB COMMENT='任务计划快照';

-- 快照计划点（发布时锁定的样点/样线/起降点）
CREATE TABLE IF NOT EXISTS field_task_plan_point (
  plan_point_id INT PRIMARY KEY AUTO_INCREMENT,
  snapshot_id   INT NOT NULL,
  site_id       INT DEFAULT NULL COMMENT '来源 field_survey_site.site_id',
  parent_id     INT DEFAULT NULL COMMENT '所属样线ID',
  name          VARCHAR(128) NOT NULL,
  site_type     VARCHAR(16) NOT NULL COMMENT 'TRANSECT_LINE/SAMPLE_POINT/TAKEOFF',
  lng           DECIMAL(11,8) DEFAULT NULL,
  lat           DECIMAL(10,8) DEFAULT NULL,
  radius_m      INT NOT NULL DEFAULT 30 COMMENT '到达半径（米）',
  min_photo     INT NOT NULL DEFAULT 1 COMMENT '最低照片数',
  required      TINYINT NOT NULL DEFAULT 1 COMMENT '是否必到',
  survey_order  INT NOT NULL DEFAULT 0,
  note          VARCHAR(500) DEFAULT NULL,
  INDEX idx_snapshot (snapshot_id),
  INDEX idx_site (site_id),
  CONSTRAINT chk_plan_point_radius CHECK (radius_m >= 0),
  CONSTRAINT chk_plan_point_photo CHECK (min_photo >= 0)
) ENGINE=InnoDB COMMENT='快照计划点/样线';

-- 任务分派记录（负责人、执行人、接收状态）
CREATE TABLE IF NOT EXISTS field_task_assignment (
  assign_id    INT PRIMARY KEY AUTO_INCREMENT,
  task_id      INT NOT NULL,
  leader_id    INT DEFAULT NULL COMMENT '负责人',
  executor_id  INT NOT NULL COMMENT '执行人',
  assigned_by  INT NOT NULL COMMENT '分派操作人',
  assigned_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  status       VARCHAR(16) NOT NULL DEFAULT 'ASSIGNED' COMMENT 'ASSIGNED/ACCEPTED/REJECTED',
  accepted_at  DATETIME DEFAULT NULL,
  note         VARCHAR(500) DEFAULT NULL,
  INDEX idx_task (task_id),
  INDEX idx_executor (executor_id)
) ENGINE=InnoDB COMMENT='任务分派记录';

-- 异常审批（定位失败手工补位、漏点等）
CREATE TABLE IF NOT EXISTS field_task_exception (
  exception_id   INT PRIMARY KEY AUTO_INCREMENT,
  task_id        INT NOT NULL,
  site_id        INT DEFAULT NULL COMMENT '关联计划点',
  executor_id    INT NOT NULL,
  exception_type VARCHAR(32) NOT NULL DEFAULT 'LOCATION_REPAIR' COMMENT 'LOCATION_REPAIR/MISSED_POINT/OTHER',
  reason         VARCHAR(500) NOT NULL,
  original_lng   DECIMAL(11,8) DEFAULT NULL COMMENT '原始定位经度',
  original_lat   DECIMAL(10,8) DEFAULT NULL COMMENT '原始定位纬度',
  corrected_lng  DECIMAL(11,8) DEFAULT NULL COMMENT '修正后经度',
  corrected_lat  DECIMAL(10,8) DEFAULT NULL COMMENT '修正后纬度',
  status         VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/APPROVED/REJECTED',
  approver_id    INT DEFAULT NULL,
  approve_reason VARCHAR(500) DEFAULT NULL,
  created_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  approved_at    DATETIME DEFAULT NULL,
  INDEX idx_task (task_id),
  INDEX idx_status (status),
  INDEX idx_site (site_id)
) ENGINE=InnoDB COMMENT='任务例外/手工补位审批';

-- 成果验收记录（通过/退回，保留每次处理历史）
CREATE TABLE IF NOT EXISTS field_task_acceptance (
  acceptance_id       INT PRIMARY KEY AUTO_INCREMENT,
  task_id             INT NOT NULL,
  plan_version        INT DEFAULT NULL,
  result              VARCHAR(16) NOT NULL COMMENT 'PASS/REJECT',
  reason              VARCHAR(500) DEFAULT NULL,
  operator_id         INT NOT NULL,
  required_points     INT NOT NULL DEFAULT 0 COMMENT '必到点数',
  visited_points      INT NOT NULL DEFAULT 0 COMMENT '已到点数',
  approved_exceptions INT NOT NULL DEFAULT 0 COMMENT '已批准例外数',
  material_ok         TINYINT NOT NULL DEFAULT 1 COMMENT '材料数量是否达标',
  created_at          DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_task (task_id),
  INDEX idx_created (created_at)
) ENGINE=InnoDB COMMENT='任务成果验收记录';
