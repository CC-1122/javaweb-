package com.senzhi.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.senzhi.common.result.BusinessException;
import com.senzhi.entity.*;
import com.senzhi.mapper.*;
import com.senzhi.service.TaskService;
import com.senzhi.service.NotificationService;
import com.senzhi.service.SysUserRoleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.OutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

/** 野外调查任务全流程 Service 实现 */
@Service
@Transactional
public class TaskServiceImpl implements TaskService {

    // 终态
    private static final String STATUS_COMPLETED    = "COMPLETED";
    private static final String STATUS_CANCELLED    = "CANCELLED";
    // 流转状态
    private static final String STATUS_DRAFT         = "DRAFT";
    private static final String STATUS_TO_ACCEPT     = "TO_ACCEPT";
    private static final String STATUS_TO_START      = "TO_START";
    private static final String STATUS_IN_PROGRESS   = "IN_PROGRESS";
    private static final String STATUS_TO_ACCEPTANCE = "TO_ACCEPTANCE";
    private static final String STATUS_NEED_FIX      = "NEED_FIX";

    private static final double EARTH_RADIUS_M = 6371000.0;

    @Autowired private FieldTaskMapper taskMapper;
    @Autowired private FieldSurveySiteMapper siteMapper;
    @Autowired private FieldDroneFlightMapper flightMapper;
    @Autowired private FieldProjectMapper projectMapper;
    @Autowired private FieldWorkAreaMapper areaMapper;
    @Autowired private FieldSubAreaMapper subAreaMapper;
    @Autowired private FieldTaskPlanSnapshotMapper snapshotMapper;
    @Autowired private FieldTaskPlanPointMapper planPointMapper;
    @Autowired private BizObservationMapper obsMapper;
    @Autowired private NotificationService notificationService;
    @Autowired private OrgMemberMapper memberMapper;
    @Autowired private SysUserRoleService userRoleService;

    // ==================== 基础 CRUD ====================

    @Override
    public FieldTask create(FieldTask task, Integer userId) {
        // 校验项目
        FieldProject project = projectMapper.selectById(task.getProjectId());
        if (project == null) {
            throw new BusinessException("项目不存在");
        }
        assertOrgManager(project.getOrgId(), userId);
        // 校验作业区
        FieldWorkArea area = areaMapper.selectById(task.getAreaId());
        if (area == null || (area.getDeletedFlag() != null && area.getDeletedFlag() == 1)) {
            throw new BusinessException("作业区不存在");
        }
        if (!project.getOrgId().equals(area.getOrgId())) {
            throw new BusinessException("项目和作业区不属于同一单位");
        }
        if (task.getTaskNo() == null || task.getTaskNo().trim().isEmpty()) {
            throw new BusinessException("任务编号不能为空");
        }
        if (task.getExecMethod() == null || task.getExecMethod().isEmpty()) {
            throw new BusinessException("执行方式不能为空（GROUND / DRONE）");
        }
        // 默认值
        if (task.getScopeType() == null) task.setScopeType("FULL_AREA");
        if (task.getPlanVersion() == null) task.setPlanVersion(1);
        if (task.getPriority() == null) task.setPriority(2);
        task.setStatus(STATUS_DRAFT);
        task.setDeletedFlag(0);
        task.setCreatedAt(LocalDateTime.now());
        taskMapper.insert(task);
        return task;
    }

    @Override
    public PageInfo<FieldTask> list(Integer orgId, Integer executorId, String status,
                                    int pageNum, int pageSize) {
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        // 单位过滤下推到 SQL（EXISTS 子查询），保证 total 与实际结果一致
        List<FieldTask> list = taskMapper.selectListByOrg(executorId, status, orgId);
        return new PageInfo<FieldTask>(list);
    }

    @Override
    public PageInfo<FieldTask> listForUser(Integer orgId, Integer executorId, String status,
                                           int pageNum, int pageSize, Integer userId) {
        boolean admin = isAdmin(userId);
        boolean manager = hasRole(userId, "ORG_MGR");
        if (!admin && !manager) executorId = userId;
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        List<FieldTask> list = taskMapper.selectAccessibleList(
                orgId, executorId, status, userId, manager, admin);
        return new PageInfo<FieldTask>(list);
    }

    @Override
    public FieldTask getById(Integer taskId) {
        FieldTask t = taskMapper.selectById(taskId);
        if (t == null) {
            throw new BusinessException("任务不存在");
        }
        return t;
    }

    @Override
    public void update(FieldTask task, Integer userId) {
        FieldTask existing = getById(task.getTaskId());
        checkTaskAccess(existing.getTaskId(), userId, true);
        if (!STATUS_DRAFT.equals(existing.getStatus())) {
            throw new BusinessException("仅 DRAFT 状态的任务可修改，当前状态: " + existing.getStatus());
        }
        // 不允许修改 projectId/areaId 等核心关联字段
        taskMapper.update(task);
    }

    // ==================== 状态流转 ====================

    @Override
    public void publish(Integer taskId, Integer operatorId) {
        FieldTask t = getById(taskId);
        checkTaskAccess(taskId, operatorId, true);
        String cur = t.getStatus();
        if (!STATUS_DRAFT.equals(cur) && !STATUS_TO_ACCEPT.equals(cur)) {
            throw new BusinessException("当前状态 [" + cur + "] 不允许发布，需 DRAFT 或 TO_ACCEPT");
        }
        FieldWorkArea area = areaMapper.selectById(t.getAreaId());
        if (area == null || area.getStatus() == null || area.getStatus() != 1
                || area.getBoundaryJson() == null || area.getBoundaryJson().trim().isEmpty()) {
            throw new BusinessException("发布前必须为作业区保存有效边界");
        }
        if (t.getStartTime() != null && t.getEndTime() != null
                && t.getStartTime().isAfter(t.getEndTime())) {
            throw new BusinessException("任务开始时间不能晚于结束时间");
        }

        FieldSubArea subArea = null;
        if (t.getSubAreaId() != null) {
            subArea = subAreaMapper.selectById(t.getSubAreaId());
            if (subArea == null || !t.getAreaId().equals(subArea.getAreaId())) {
                throw new BusinessException("发布失败：分区不存在或不属于该作业区");
            }
        }

        List<FieldSurveySite> sites = siteMapper.selectList(taskId, null, null);
        if (sites.isEmpty()) {
            throw new BusinessException("发布失败：任务至少需要 1 个计划点或起降点/样线");
        }
        boolean hasValidPoint = false;
        boolean hasTakeoff = false;
        boolean hasTransect = false;
        for (FieldSurveySite site : sites) {
            if (site.getSiteType() == null || site.getSiteType().trim().isEmpty()) {
                throw new BusinessException("发布失败：计划点 [" + site.getName() + "] 未设置类型");
            }
            if ("TAKEOFF".equals(site.getSiteType())) hasTakeoff = true;
            if ("TRANSECT_LINE".equals(site.getSiteType())) hasTransect = true;
            boolean pointLike = !"TRANSECT_LINE".equals(site.getSiteType());
            if (pointLike && site.getLng() != null && site.getLat() != null) {
                hasValidPoint = true;
            }
            if (site.getLng() != null
                    && (site.getLng().doubleValue() < -180 || site.getLng().doubleValue() > 180)) {
                throw new BusinessException("发布失败：计划点 [" + site.getName() + "] 经度超出 ±180°");
            }
            if (site.getLat() != null
                    && (site.getLat().doubleValue() < -90 || site.getLat().doubleValue() > 90)) {
                throw new BusinessException("发布失败：计划点 [" + site.getName() + "] 纬度超出 ±90°");
            }
            if (pointLike && site.getRadiusM() != null
                    && (site.getRadiusM() < 30 || site.getRadiusM() > 300)) {
                throw new BusinessException("发布失败：计划点 [" + site.getName() + "] 到达半径应在 30–300 米");
            }
            if (pointLike && site.getMinPhoto() != null
                    && (site.getMinPhoto() < 0 || site.getMinPhoto() > 20)) {
                throw new BusinessException("发布失败：计划点 [" + site.getName() + "] 最低照片数应在 0–20 张");
            }
        }
        if ("GROUND".equals(t.getExecMethod())) {
            if (!hasValidPoint) throw new BusinessException("地面走查任务发布前至少需要一个有效计划点位");
        } else if ("DRONE".equals(t.getExecMethod())) {
            if (!hasTakeoff) throw new BusinessException("无人机任务发布前需要设置起降点（TAKEOFF）");
            if (!hasTransect) throw new BusinessException("无人机任务发布前需要设置至少 1 条样线（TRANSECT_LINE）");
        } else {
            throw new BusinessException("发布失败：执行方式未知 [" + t.getExecMethod() + "]");
        }

        // 计划版本：同一版本已发布过则自动升版（重开计划生成新版本）
        int version = t.getPlanVersion() == null ? 1 : t.getPlanVersion();
        if (snapshotMapper.selectByTaskVersion(taskId, version) != null) {
            version++;
        }

        FieldTaskPlanSnapshot snapshot = new FieldTaskPlanSnapshot();
        snapshot.setTaskId(taskId);
        snapshot.setPlanVersion(version);
        snapshot.setAreaId(t.getAreaId());
        snapshot.setSubAreaId(t.getSubAreaId());
        snapshot.setBoundaryType(area.getBoundaryType());
        snapshot.setBoundaryJson(area.getBoundaryJson());
        snapshot.setSubAreaBoundaryJson(subArea == null ? null : subArea.getBoundaryJson());
        snapshot.setCenterLng(area.getCenterLng());
        snapshot.setCenterLat(area.getCenterLat());
        snapshot.setScopeType(t.getScopeType());
        snapshot.setScopeJson(t.getScopeJson());
        snapshot.setExecMethod(t.getExecMethod());
        snapshot.setSurveyGoal(t.getSurveyGoal());
        snapshot.setMaterialReq(t.getMaterialReq());
        snapshot.setPointCount(sites.size());
        snapshot.setPublishedBy(operatorId);
        snapshotMapper.insert(snapshot);

        List<FieldTaskPlanPoint> points = new java.util.ArrayList<>(sites.size());
        for (FieldSurveySite site : sites) {
            FieldTaskPlanPoint p = new FieldTaskPlanPoint();
            p.setSnapshotId(snapshot.getSnapshotId());
            p.setSiteId(site.getSiteId());
            p.setParentId(site.getParentId());
            p.setName(site.getName());
            p.setSiteType(site.getSiteType());
            p.setLng(site.getLng());
            p.setLat(site.getLat());
            p.setRadiusM(site.getRadiusM() == null ? 30 : site.getRadiusM());
            p.setMinPhoto(site.getMinPhoto() == null ? 1 : site.getMinPhoto());
            p.setRequired(site.getRequired() == null ? 1 : site.getRequired());
            p.setSurveyOrder(site.getSurveyOrder() == null ? 0 : site.getSurveyOrder());
            p.setNote(site.getNote());
            points.add(p);
        }
        planPointMapper.batchInsert(points);

        t.setPlanVersion(version);
        t.setStatus(STATUS_TO_ACCEPT);
        taskMapper.update(t);
    }

    @Override
    public FieldTaskPlanSnapshot getLatestPlan(Integer taskId) {
        return snapshotMapper.selectLatestByTask(taskId);
    }

    @Override
    public List<FieldTaskPlanPoint> listPlanPoints(Integer snapshotId) {
        if (snapshotId == null) {
            return java.util.Collections.emptyList();
        }
        return planPointMapper.selectBySnapshotId(snapshotId);
    }

    @Override
    public void accept(Integer taskId, Integer executorId, Integer userId) {
        FieldTask t = getById(taskId);
        FieldProject project = projectMapper.selectById(t.getProjectId());
        boolean selfAccept = userId.equals(executorId) && !hasRole(userId, "ORG_MGR") && !isAdmin(userId);
        if (selfAccept) requireMember(project.getOrgId(), userId);
        else assertOrgManager(project.getOrgId(), userId);
        requireMember(project.getOrgId(), executorId);
        if (!STATUS_TO_ACCEPT.equals(t.getStatus())) {
            throw new BusinessException("当前状态 [" + t.getStatus() + "] 不允许接单，需 TO_ACCEPT");
        }
        t.setStatus(STATUS_TO_START);
        t.setExecutorId(executorId);
        taskMapper.update(t);

        // 站内通知：提醒执行人接收任务
        if (executorId != null) {
            notificationService.send(executorId,
                    "您有新的野外任务待开始：" + t.getName(), "TASK", taskId);
        }
    }

    @Override
    public void start(Integer taskId, Integer userId) {
        FieldTask t = getById(taskId);
        requireExecutor(t, userId);
        if (!STATUS_TO_START.equals(t.getStatus())) {
            throw new BusinessException("当前状态 [" + t.getStatus() + "] 不允许开始，需 TO_START");
        }
        t.setStatus(STATUS_IN_PROGRESS);
        t.setStartTime(LocalDateTime.now());
        taskMapper.update(t);
    }

    @Override
    public void submit(Integer taskId, Integer userId) {
        FieldTask t = getById(taskId);
        requireExecutor(t, userId);
        String cur = t.getStatus();
        if (!STATUS_IN_PROGRESS.equals(cur) && !STATUS_NEED_FIX.equals(cur)) {
            throw new BusinessException("当前状态 [" + cur + "] 不允许提交，需 IN_PROGRESS 或 NEED_FIX");
        }
        List<BizObservation> observations = obsMapper.selectList(null, null, taskId, null, null);
        if (observations.isEmpty()) throw new BusinessException("至少提交一条现场观察后才能申请验收");
        List<FieldSurveySite> sites = siteMapper.selectList(taskId, null, null);
        for (FieldSurveySite site : sites) {
            if ("TRANSECT_LINE".equals(site.getSiteType())) continue;
            if (site.getRequired() != null && site.getRequired() == 1) {
                boolean reached = false;
                for (BizObservation observation : observations) {
                    if (site.getSiteId().equals(observation.getSiteId())) { reached = true; break; }
                }
                if (!reached) throw new BusinessException("必到点 " + site.getName() + " 尚无关联观察记录");
            }
        }
        t.setStatus(STATUS_TO_ACCEPTANCE);
        taskMapper.update(t);
    }

    @Override
    public void cancel(Integer taskId, String reason, Integer userId) {
        FieldTask t = getById(taskId);
        checkTaskAccess(taskId, userId, true);
        String cur = t.getStatus();
        if (STATUS_COMPLETED.equals(cur) || STATUS_CANCELLED.equals(cur)) {
            throw new BusinessException("终态任务不可取消");
        }
        t.setStatus(STATUS_CANCELLED);
        t.setCancelReason(reason);
        taskMapper.update(t);
    }

    @Override
    public void acceptResult(Integer taskId, Integer userId) {
        FieldTask t = getById(taskId);
        checkTaskAccess(taskId, userId, true);
        if (!STATUS_TO_ACCEPTANCE.equals(t.getStatus())) {
            throw new BusinessException("当前状态 [" + t.getStatus() + "] 不允许验收通过，需 TO_ACCEPTANCE");
        }
        t.setStatus(STATUS_COMPLETED);
        t.setEndTime(LocalDateTime.now());
        taskMapper.update(t);

        if (t.getExecutorId() != null) {
            notificationService.send(t.getExecutorId(),
                    "任务已通过验收：" + t.getName(), "TASK", taskId);
        }
    }

    @Override
    public void rejectResult(Integer taskId, String reason, Integer userId) {
        FieldTask t = getById(taskId);
        checkTaskAccess(taskId, userId, true);
        if (!STATUS_TO_ACCEPTANCE.equals(t.getStatus())) {
            throw new BusinessException("当前状态 [" + t.getStatus() + "] 不允许验收驳回，需 TO_ACCEPTANCE");
        }
        t.setStatus(STATUS_NEED_FIX);
        t.setCancelReason(reason);
        taskMapper.update(t);

        if (t.getExecutorId() != null) {
            notificationService.send(t.getExecutorId(),
                    "任务成果被退回，需补正：" + t.getName()
                            + (reason == null ? "" : "（" + reason + "）"), "TASK", taskId);
        }
    }

    // ==================== 样点 / 样线 ====================

    @Override
    public FieldSurveySite addSite(FieldSurveySite site, Integer userId) {
        FieldTask t = getById(site.getTaskId());
        checkTaskAccess(t.getTaskId(), userId, true);
        // 草稿或已取消不允许添加样点
        if (!STATUS_DRAFT.equals(t.getStatus())) {
            throw new BusinessException("当前任务状态不允许添加样点");
        }
        validateCoordinate(site.getLng(), site.getLat());
        if (site.getRequired() == null) site.setRequired(1);
        if (site.getMinPhoto() == null) site.setMinPhoto(1);
        if (site.getRadiusM() == null) site.setRadiusM(30);
        if (site.getName() == null || site.getName().trim().isEmpty()) throw new BusinessException("点位名称不能为空");
        if (site.getRadiusM() < 30 || site.getRadiusM() > 300) throw new BusinessException("到达半径须为 30-300 米");
        if (site.getMinPhoto() < 0 || site.getMinPhoto() > 20) throw new BusinessException("最低照片数须为 0-20 张");
        if (site.getRequired() != null && site.getRequired() == 1 && site.getMinPhoto() < 1) {
            throw new BusinessException("必到点至少需要 1 张照片");
        }
        if (site.getSiteType() == null) site.setSiteType("POINT");
        if (site.getSurveyOrder() == null) site.setSurveyOrder(siteMapper.selectList(t.getTaskId(), null, null).size() + 1);
        siteMapper.insert(site);
        return site;
    }

    @Override
    public List<FieldSurveySite> listSites(Integer taskId) {
        return siteMapper.selectList(taskId, null, null);
    }

    // ==================== GPS 校验 ====================

    private double haversineM(BigDecimal lng1, BigDecimal lat1, BigDecimal lng2, BigDecimal lat2) {
        double rlng1 = Math.toRadians(lng1.doubleValue());
        double rlat1 = Math.toRadians(lat1.doubleValue());
        double rlng2 = Math.toRadians(lng2.doubleValue());
        double rlat2 = Math.toRadians(lat2.doubleValue());
        double dLat = rlat2 - rlat1;
        double dLng = rlng2 - rlng1;
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                 + Math.cos(rlat1) * Math.cos(rlat2)
                 * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return EARTH_RADIUS_M * c;
    }

    @Override
    public boolean checkGps(Integer taskId, BigDecimal lng, BigDecimal lat) {
        validateCoordinate(lng, lat);
        FieldTask t = getById(taskId);
        FieldWorkArea area = areaMapper.selectById(t.getAreaId());
        if (area == null || area.getCenterLng() == null || area.getCenterLat() == null) {
            return false;
        }
        double dist = haversineM(lng, lat, area.getCenterLng(), area.getCenterLat());
        if (dist > 5000) return false;
        List<FieldSurveySite> sites = siteMapper.selectList(taskId, null, null);
        if (sites.isEmpty()) return true;
        for (FieldSurveySite site : sites) {
            if (site.getLng() == null || site.getLat() == null) continue;
            double siteDistance = haversineM(lng, lat, site.getLng(), site.getLat());
            if (siteDistance <= (site.getRadiusM() == null ? 30 : site.getRadiusM())) return true;
        }
        return false;
    }

    // ==================== 我的任务 / 观察记录 ====================

    @Override
    public PageInfo<FieldTask> listMyTasks(Integer userId, String status, int pageNum, int pageSize) {
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        List<FieldTask> list = taskMapper.selectList(null, null, userId, status);
        return new PageInfo<>(list);
    }

    @Override
    public BizObservation submitObservation(Integer taskId, Integer userId, BigDecimal lng, BigDecimal lat,
                                            Integer speciesId, String tentativeName, String description,
                                            Integer siteId, String locSource, BigDecimal locPrecision) {
        FieldTask task = taskMapper.selectById(taskId);
        if (task == null) {
            throw new BusinessException("任务不存在");
        }
        requireExecutor(task, userId);
        validateCoordinate(lng, lat);
        if (!STATUS_IN_PROGRESS.equals(task.getStatus()) && !STATUS_NEED_FIX.equals(task.getStatus())) {
            throw new BusinessException("只有进行中或需补正的任务可以提交观察");
        }
        if (!checkGps(taskId, lng, lat)) {
            throw new BusinessException("当前位置不在作业区或所选点位的到达半径内");
        }
        if (siteId != null) {
            FieldSurveySite site = siteMapper.selectById(siteId);
            if (site == null || !taskId.equals(site.getTaskId())) throw new BusinessException("点位与任务不匹配");
        }
        if (locSource == null) locSource = "MANUAL";
        if (!java.util.Arrays.asList("GPS", "MANUAL", "MAP", "SIMULATED").contains(locSource)) {
            throw new BusinessException("位置来源不正确");
        }
        BizObservation obs = new BizObservation();
        obs.setTaskId(taskId);
        obs.setObserverId(userId);
        // org_id 不在 field_task 表，通过关联的 field_project 取
        FieldProject project = projectMapper.selectById(task.getProjectId());
        if (project != null) obs.setOrgId(project.getOrgId());
        obs.setAreaId(task.getAreaId());
        obs.setSiteId(siteId);
        obs.setLng(lng);
        obs.setLat(lat);
        obs.setSpeciesId(speciesId);
        obs.setTentativeName(tentativeName);
        obs.setDescription(description);
        obs.setAuditStatus(0);
        obs.setDeletedFlag(0);
        obs.setLocSource(locSource);
        obs.setLocPrecision(locPrecision);
        obs.setObsDate(java.time.LocalDate.now());
        obs.setCreatedAt(LocalDateTime.now());
        obsMapper.insert(obs);
        return obs;
    }

    @Override
    public List<BizObservation> listObservationsByTask(Integer taskId) {
        return obsMapper.selectList(null, null, taskId, null, null);
    }

    // ==================== 导出 ====================

    @Override
    public List<FieldTask> listForExport(Integer orgId, Integer executorId, String status, Integer userId) {
        boolean admin = isAdmin(userId);
        boolean manager = hasRole(userId, "ORG_MGR");
        if (!admin && !manager) executorId = userId;
        return taskMapper.selectAccessibleList(orgId, executorId, status, userId, manager, admin);
    }

    @Override
    public void writeTaskCsv(OutputStream os, List<FieldTask> tasks) {
        try {
            // 表头
            os.write("任务编号,任务名称,执行方式,执行人,优先级,状态,创建时间\n"
                    .getBytes(StandardCharsets.UTF_8));
            for (FieldTask t : tasks) {
                StringBuilder sb = new StringBuilder();
                sb.append(safe(t.getTaskNo())).append(',');
                sb.append(safe(t.getName())).append(',');
                sb.append(safe(t.getExecMethod())).append(',');
                sb.append(t.getExecutorId() != null ? t.getExecutorId() : "").append(',');
                sb.append(t.getPriority() != null ? t.getPriority() : "").append(',');
                sb.append(safe(t.getStatus())).append(',');
                sb.append(t.getCreatedAt() != null ? t.getCreatedAt().toString() : "");
                sb.append('\n');
                os.write(sb.toString().getBytes(StandardCharsets.UTF_8));
            }
        } catch (java.io.IOException e) {
            throw new BusinessException("写出 CSV 失败: " + e.getMessage());
        }
    }

    @Override
    public List<BizObservation> listObservationsForExport(Integer taskId, Integer orgId, Integer userId) {
        if (taskId != null) checkTaskAccess(taskId, userId, true);
        if (isAdmin(userId)) return obsMapper.selectList(null, orgId, taskId, null, null);
        if (orgId != null) {
            assertOrgManager(orgId, userId);
            return obsMapper.selectList(null, orgId, taskId, null, null);
        }
        List<BizObservation> scoped = new java.util.ArrayList<BizObservation>();
        for (OrgMember membership : memberMapper.selectList(null, userId, 1)) {
            if (hasRole(userId, "ORG_MGR")) {
                scoped.addAll(obsMapper.selectList(null, membership.getOrgId(), taskId, null, null));
            }
        }
        return scoped;
    }

    @Override
    public void checkTaskAccess(Integer taskId, Integer userId, boolean manage) {
        FieldTask task = getById(taskId);
        if (isAdmin(userId)) return;
        FieldProject project = projectMapper.selectById(task.getProjectId());
        if (project == null) throw new BusinessException(404, "任务所属项目不存在");
        if (manage) {
            assertOrgManager(project.getOrgId(), userId);
            return;
        }
        if (userId.equals(task.getExecutorId())) return;
        if (hasRole(userId, "ORG_MGR") && isMember(project.getOrgId(), userId)) return;
        throw new BusinessException(403, "无权访问该任务或其他单位的数据");
    }

    @Override
    public void deleteTask(Integer taskId, Integer userId) {
        FieldTask task = getById(taskId);
        checkTaskAccess(taskId, userId, true);
        if (!STATUS_DRAFT.equals(task.getStatus()) && !STATUS_CANCELLED.equals(task.getStatus())) {
            throw new BusinessException("只有草稿或已取消任务可以删除");
        }
        if (!obsMapper.selectList(null, null, taskId, null, null).isEmpty()) {
            throw new BusinessException("已有现场成果的任务只能归档，不能删除");
        }
        taskMapper.logicDelete(taskId);
    }

    private void requireExecutor(FieldTask task, Integer userId) {
        if (isAdmin(userId)) return;
        if (!userId.equals(task.getExecutorId())) {
            throw new BusinessException(403, "只有任务执行人可以执行此操作");
        }
    }

    private void assertOrgManager(Integer orgId, Integer userId) {
        if (isAdmin(userId)) return;
        if (!hasRole(userId, "ORG_MGR") || !isMember(orgId, userId)) {
            throw new BusinessException(403, "仅本单位管理者可执行此操作");
        }
    }

    private void requireMember(Integer orgId, Integer userId) {
        if (!isAdmin(userId) && !isMember(orgId, userId)) {
            throw new BusinessException(403, "执行人必须是本单位的有效成员");
        }
    }

    private boolean isMember(Integer orgId, Integer userId) {
        return orgId != null && userId != null
                && !memberMapper.selectList(orgId, userId, 1).isEmpty();
    }

    private boolean isAdmin(Integer userId) {
        return hasRole(userId, "ADMIN") || hasRole(userId, "SUPER_ADMIN");
    }

    private boolean hasRole(Integer userId, String role) {
        List<String> roles = userRoleService.getRoleCodesByUserId(userId);
        return roles != null && roles.contains(role);
    }

    private void validateCoordinate(BigDecimal lng, BigDecimal lat) {
        if (lng == null || lat == null
                || lng.abs().compareTo(BigDecimal.valueOf(180)) > 0
                || lat.abs().compareTo(BigDecimal.valueOf(90)) > 0) {
            throw new BusinessException("经纬度超出有效范围");
        }
    }

    @Override
    public void writeObservationCsv(OutputStream os, List<BizObservation> obsList) {
        try {
            os.write("观察ID,观察人,任务ID,日期,经度,纬度,数量,生境,备注\n"
                    .getBytes(StandardCharsets.UTF_8));
            for (BizObservation o : obsList) {
                StringBuilder sb = new StringBuilder();
                sb.append(o.getObsId() != null ? o.getObsId() : "").append(',');
                sb.append(o.getObserverId() != null ? o.getObserverId() : "").append(',');
                sb.append(o.getTaskId() != null ? o.getTaskId() : "").append(',');
                sb.append(o.getObsDate() != null ? o.getObsDate().toString() : "").append(',');
                sb.append(o.getLng() != null ? o.getLng() : "").append(',');
                sb.append(o.getLat() != null ? o.getLat() : "").append(',');
                sb.append(o.getQuantity() != null ? o.getQuantity() : "").append(',');
                sb.append(safe(o.getHabitat())).append(',');
                sb.append(safe(o.getDescription()));
                sb.append('\n');
                os.write(sb.toString().getBytes(StandardCharsets.UTF_8));
            }
        } catch (java.io.IOException e) {
            throw new BusinessException("写出 CSV 失败: " + e.getMessage());
        }
    }

    private String safe(String s) {
        if (s == null) return "";
        // 避免电子表格把用户文本当作公式执行。
        if (s.matches("^[=+@\\-].*")) s = "'" + s;
        // CSV 安全：引号包裹 + 转义内部引号
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }
}
