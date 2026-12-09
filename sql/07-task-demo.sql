-- =====================================================================
-- 7 号模块演示数据：任务分派、异常审批、验收、采集状态
-- 依赖：schema.sql、init-data.sql、07-task-workflow.sql
-- 说明：固定使用 9001-9010 主键区间，可重复执行
-- =====================================================================

USE senzhi_platform;

-- ---------- 清理旧演示数据 ----------
DELETE FROM field_task_acceptance WHERE task_id BETWEEN 9001 AND 9010;
DELETE FROM field_task_exception WHERE task_id BETWEEN 9001 AND 9010;
DELETE FROM field_task_assignment WHERE task_id BETWEEN 9001 AND 9010;
DELETE FROM field_drone_flight WHERE task_id BETWEEN 9001 AND 9010;
DELETE FROM field_task_plan_point WHERE snapshot_id IN
  (SELECT snapshot_id FROM field_task_plan_snapshot WHERE task_id BETWEEN 9001 AND 9010);
DELETE FROM field_task_plan_snapshot WHERE task_id BETWEEN 9001 AND 9010;
DELETE FROM biz_file_relation WHERE target_type = 'OBSERVATION' AND target_id BETWEEN 9001 AND 9010;
DELETE FROM biz_file WHERE file_id BETWEEN 9001 AND 9010;
DELETE FROM biz_observation WHERE obs_id BETWEEN 9001 AND 9010;
DELETE FROM field_survey_site WHERE site_id BETWEEN 9001 AND 9010;
DELETE FROM field_task WHERE task_id BETWEEN 9001 AND 9010;

-- ---------- 任务 ----------
INSERT INTO field_task
  (task_id, project_id, area_id, sub_area_id, task_no, name, exec_method, target_id,
   survey_goal, priority, start_time, end_time, leader_id, executor_id, scope_type,
   scope_json, plan_version, material_req, status, cancel_reason, deleted_flag, created_at, updated_at)
VALUES
  (9001, 1, 1, 1, 'T-DEMO-001', '7号演示-校园乔木验收', 'GROUND', NULL,
   '演示必到点、照片与例外验收', 2, '2026-12-01 08:00:00', '2026-12-02 18:00:00',
   5, 6, 'FULL_AREA', NULL, 1, '每个必到点至少 1 张照片', 'COMPLETED', NULL, 0,
   '2026-12-01 08:00:00', '2026-12-02 18:30:00'),
  (9002, 1, 1, NULL, 'T-DEMO-002', '7号演示-无人机样线（草稿）', 'DRONE', NULL,
   '演示发布快照与起飞点/样线校验', 2, '2026-12-08 09:00:00', '2026-12-09 18:00:00',
   5, 6, 'FULL_AREA', NULL, 1, '起降点与样线影像', 'DRAFT', NULL, 0,
   NOW(), NOW());

-- ---------- 原始计划点 ----------
INSERT INTO field_survey_site
  (site_id, task_id, parent_id, name, site_type, lng, lat, radius_m, min_photo, required, survey_order, note)
VALUES
  (9001, 9001, NULL, '演示点A', 'SAMPLE_POINT', 116.34300000, 40.01100000, 50, 1, 1, 1, '必到点'),
  (9002, 9001, NULL, '演示点B（选到）', 'SAMPLE_POINT', 116.34400000, 40.01200000, 60, 1, 0, 2, '选到点'),
  (9003, 9002, NULL, '演示起飞点', 'TAKEOFF', 116.34100000, 40.01100000, 50, 1, 1, 0, '无人机起飞点'),
  (9004, 9002, NULL, '演示样线1', 'TRANSECT_LINE', 116.34150000, 40.01150000, 30, 0, 0, 1, '无人机样线');

-- ---------- 计划快照 ----------
INSERT INTO field_task_plan_snapshot
  (snapshot_id, task_id, plan_version, area_id, sub_area_id, boundary_type, boundary_json,
   sub_area_boundary_json, center_lng, center_lat, scope_type, scope_json, exec_method,
   survey_goal, material_req, point_count, published_by, published_at)
VALUES
  (9001, 9001, 1, 1, 1, 'POLYGON',
   '{"coordinates":[[116.342,40.010],[116.346,40.010],[116.346,40.015],[116.342,40.015],[116.342,40.010]]}',
   '{"coordinates":[[116.342,40.010],[116.3463,40.010],[116.3463,40.0128],[116.342,40.0128],[116.342,40.010]]}',
   116.34400000, 40.01250000, 'FULL_AREA', NULL, 'GROUND',
   '演示必到点、照片与例外验收', '每个必到点至少 1 张照片', 2, 1, '2026-12-01 07:50:00');

INSERT INTO field_task_plan_point
  (plan_point_id, snapshot_id, site_id, parent_id, name, site_type, lng, lat,
   radius_m, min_photo, required, survey_order, note)
VALUES
  (9001, 9001, 9001, NULL, '演示点A', 'SAMPLE_POINT', 116.34300000, 40.01100000, 50, 1, 1, 1, '必到点'),
  (9002, 9001, 9002, NULL, '演示点B（选到）', 'SAMPLE_POINT', 116.34400000, 40.01200000, 60, 1, 0, 2, '选到点');

-- ---------- 分派记录 ----------
INSERT INTO field_task_assignment
  (assign_id, task_id, leader_id, executor_id, assigned_by, assigned_at, status, accepted_at, note)
VALUES
  (9001, 9001, 5, 6, 1, '2026-12-01 08:05:00', 'ACCEPTED', '2026-12-01 08:10:00', '演示分派');

-- ---------- 异常审批 ----------
INSERT INTO field_task_exception
  (exception_id, task_id, site_id, executor_id, exception_type, reason,
   original_lng, original_lat, corrected_lng, corrected_lat, status,
   approver_id, approve_reason, created_at, approved_at)
VALUES
  (9001, 9001, 9002, 6, 'LOCATION_REPAIR', '演示：GPS 漂移，手工补位',
   116.34390000, 40.01190000, 116.34400000, 40.01200000, 'APPROVED',
   1, '演示审批通过', '2026-12-01 09:00:00', '2026-12-01 09:10:00');

-- ---------- 验收记录 ----------
INSERT INTO field_task_acceptance
  (acceptance_id, task_id, plan_version, result, reason, operator_id,
   required_points, visited_points, approved_exceptions, material_ok, created_at)
VALUES
  (9001, 9001, 1, 'PASS', NULL, 1, 1, 1, 1, 1, '2026-12-02 18:30:00');

-- ---------- 观察记录与图片 ----------
INSERT INTO biz_observation
  (obs_id, observer_id, org_id, task_id, area_id, sub_area_id, site_id, species_id,
   tentative_name, obs_date, quantity, habitat, behavior, lng, lat, loc_source,
   loc_precision, description, public_scope, audit_status, deleted_flag, created_at, updated_at)
VALUES
  (9001, 6, 1, 9001, 1, NULL, 9001, 1, NULL, '2026-12-01', 1, '校园林荫', '静止',
   116.34300000, 40.01100000, 'GPS', 3.50, '演示观察：点A乔木', 'PRIVATE', 1, 0,
   '2026-12-01 09:20:00', '2026-12-01 09:20:00');

INSERT INTO biz_file
  (file_id, original_name, stored_path, file_type, mime_type, file_size, uploader_id, created_at)
VALUES
  (9001, '演示照片.jpg', '/opt/senzhi/uploads/demo-task.jpg', 'IMAGE', 'image/jpeg', 2048, 6, '2026-12-01 09:20:00');

INSERT INTO biz_file_relation (file_id, target_type, target_id, purpose)
VALUES (9001, 'OBSERVATION', 9001, 'ATTACH');

-- ---------- 无人机架次（加分项演示） ----------
INSERT INTO field_drone_flight
  (flight_id, task_id, flight_no, operator_id, started_at, ended_at, note, anomaly, created_at)
VALUES
  (9001, 9002, 'F-DEMO-001', 6, '2026-12-08 09:30:00', '2026-12-08 10:10:00', '演示架次：起降点与样线航拍', NULL, '2026-12-08 09:30:00');
