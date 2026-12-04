package com.senzhi.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.senzhi.common.result.BusinessException;
import com.senzhi.entity.*;
import com.senzhi.mapper.*;
import com.senzhi.service.TaskService;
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

    // ==================== 基础 CRUD ====================

    @Override
    public FieldTask create(FieldTask task, Integer userId) {
        // 校验项目
        FieldProject project = projectMapper.selectById(task.getProjectId());
        if (project == null) {
            throw new BusinessException("项目不存在");
        }
        // 校验作业区
        FieldWorkArea area = areaMapper.selectById(task.getAreaId());
        if (area == null) {
            throw new BusinessException("作业区不存在");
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
        PageHelper.startPage(pageNum, pageSize);
        // orgId 需通过 project 间接过滤：先查出 orgId 下所有 projectId 再查 task
        List<FieldTask> list;
        if (orgId != null) {
            // 简单做法：先按 projectId 过滤 project，再在内存里过滤 task
            List<FieldProject> projects = projectMapper.selectList(orgId, null, null, null);
            if (projects.isEmpty()) {
                return new PageInfo<>(java.util.Collections.emptyList());
            }
            // 把 executorId 放到第一个 projectId 上不精确，改走全量后内存过滤
            list = taskMapper.selectList(null, null, executorId, status);
            list.removeIf(t -> {
                FieldProject p = projectMapper.selectById(t.getProjectId());
                return p == null || !orgId.equals(p.getOrgId());
            });
        } else {
            list = taskMapper.selectList(null, null, executorId, status);
        }
        return new PageInfo<>(list);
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
    public void update(FieldTask task) {
        FieldTask existing = getById(task.getTaskId());
        if (!STATUS_DRAFT.equals(existing.getStatus())) {
            throw new BusinessException("仅 DRAFT 状态的任务可修改，当前状态: " + existing.getStatus());
        }
        // 不允许修改 projectId/areaId 等核心关联字段
        taskMapper.update(task);
    }

    // ==================== 状态流转 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publish(Integer taskId, Integer operatorId) {
        FieldTask t = getById(taskId);
        String cur = t.getStatus();
        if (!STATUS_DRAFT.equals(cur) && !STATUS_TO_ACCEPT.equals(cur)) {
            throw new BusinessException("当前状态 [" + cur + "] 不允许发布，需 DRAFT 或 TO_ACCEPT");
        }
        if (t.getProjectId() == null) {
            throw new BusinessException("发布失败：任务未关联项目");
        }
        if (t.getAreaId() == null) {
            throw new BusinessException("发布失败：任务未选择作业区");
        }
        if (t.getStartTime() != null && t.getEndTime() != null
                && t.getStartTime().isAfter(t.getEndTime())) {
            throw new BusinessException("发布失败：开始时间不能晚于结束时间");
        }

        // 锁定作业区/分区边界
        FieldWorkArea area = areaMapper.selectById(t.getAreaId());
        if (area == null || (area.getDeletedFlag() != null && area.getDeletedFlag() == 1)) {
            throw new BusinessException("发布失败：作业区不存在或已删除");
        }
        FieldSubArea subArea = null;
        if (t.getSubAreaId() != null) {
            subArea = subAreaMapper.selectById(t.getSubAreaId());
            if (subArea == null || !t.getAreaId().equals(subArea.getAreaId())) {
                throw new BusinessException("发布失败：分区不存在或不属于该作业区");
            }
        }

        // 校验计划点
        List<FieldSurveySite> sites = siteMapper.selectList(taskId, null, null);
        if (sites.isEmpty()) {
            throw new BusinessException("发布失败：任务至少需要 1 个计划点或起降点/样线");
        }
        boolean hasTakeoff = false;
        boolean hasTransect = false;
        boolean hasLocatedPoint = false;
        for (FieldSurveySite s : sites) {
            if (s.getSiteType() == null || s.getSiteType().trim().isEmpty()) {
                throw new BusinessException("发布失败：计划点 [" + s.getName() + "] 未设置类型");
            }
            if ("TAKEOFF".equals(s.getSiteType())) hasTakeoff = true;
            if ("TRANSECT_LINE".equals(s.getSiteType())) hasTransect = true;
            if (s.getLng() != null && s.getLat() != null) hasLocatedPoint = true;
            if (s.getLng() != null
                    && (s.getLng().doubleValue() < -180 || s.getLng().doubleValue() > 180)) {
                throw new BusinessException("发布失败：计划点 [" + s.getName() + "] 经度超出 ±180°");
            }
            if (s.getLat() != null
                    && (s.getLat().doubleValue() < -90 || s.getLat().doubleValue() > 90)) {
                throw new BusinessException("发布失败：计划点 [" + s.getName() + "] 纬度超出 ±90°");
            }
            boolean pointLike = "SAMPLE_POINT".equals(s.getSiteType())
                    || "TAKEOFF".equals(s.getSiteType());
            if (pointLike && s.getRadiusM() != null
                    && (s.getRadiusM() < 30 || s.getRadiusM() > 300)) {
                throw new BusinessException("发布失败：计划点 [" + s.getName() + "] 到达半径应在 30–300 米");
            }
            if (pointLike && s.getMinPhoto() != null
                    && (s.getMinPhoto() < 0 || s.getMinPhoto() > 20)) {
                throw new BusinessException("发布失败：计划点 [" + s.getName() + "] 最低照片数应在 0–20 张");
            }
        }
        if ("GROUND".equals(t.getExecMethod())) {
            if (!hasLocatedPoint) {
                throw new BusinessException("发布失败：地面任务至少需要 1 个带坐标的计划点");
            }
        } else if ("DRONE".equals(t.getExecMethod())) {
            if (!hasTakeoff) {
                throw new BusinessException("发布失败：无人机任务需要设置起降点（TAKEOFF）");
            }
            if (!hasTransect) {
                throw new BusinessException("发布失败：无人机任务需要设置至少 1 条样线（TRANSECT_LINE）");
            }
        } else {
            throw new BusinessException("发布失败：执行方式未知 [" + t.getExecMethod() + "]");
        }

        // 同一版本已发布过则自动升版（重开计划生成新版本）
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
        for (FieldSurveySite s : sites) {
            FieldTaskPlanPoint p = new FieldTaskPlanPoint();
            p.setSnapshotId(snapshot.getSnapshotId());
            p.setSiteId(s.getSiteId());
            p.setParentId(s.getParentId());
            p.setName(s.getName());
            p.setSiteType(s.getSiteType());
            p.setLng(s.getLng());
            p.setLat(s.getLat());
            p.setRadiusM(s.getRadiusM() == null ? 30 : s.getRadiusM());
            p.setMinPhoto(s.getMinPhoto() == null ? 1 : s.getMinPhoto());
            p.setRequired(s.getRequired() == null ? 1 : s.getRequired());
            p.setSurveyOrder(s.getSurveyOrder() == null ? 0 : s.getSurveyOrder());
            p.setNote(s.getNote());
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
        if (!STATUS_TO_ACCEPT.equals(t.getStatus())) {
            throw new BusinessException("当前状态 [" + t.getStatus() + "] 不允许接单，需 TO_ACCEPT");
        }
        t.setStatus(STATUS_TO_START);
        t.setExecutorId(executorId);
        taskMapper.update(t);
    }

    @Override
    public void start(Integer taskId, Integer userId) {
        FieldTask t = getById(taskId);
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
        String cur = t.getStatus();
        if (!STATUS_IN_PROGRESS.equals(cur) && !STATUS_NEED_FIX.equals(cur)) {
            throw new BusinessException("当前状态 [" + cur + "] 不允许提交，需 IN_PROGRESS 或 NEED_FIX");
        }
        t.setStatus(STATUS_TO_ACCEPTANCE);
        taskMapper.update(t);
    }

    @Override
    public void cancel(Integer taskId, String reason, Integer userId) {
        FieldTask t = getById(taskId);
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
        if (!STATUS_TO_ACCEPTANCE.equals(t.getStatus())) {
            throw new BusinessException("当前状态 [" + t.getStatus() + "] 不允许验收通过，需 TO_ACCEPTANCE");
        }
        t.setStatus(STATUS_COMPLETED);
        t.setEndTime(LocalDateTime.now());
        taskMapper.update(t);
    }

    @Override
    public void rejectResult(Integer taskId, String reason, Integer userId) {
        FieldTask t = getById(taskId);
        if (!STATUS_TO_ACCEPTANCE.equals(t.getStatus())) {
            throw new BusinessException("当前状态 [" + t.getStatus() + "] 不允许验收驳回，需 TO_ACCEPTANCE");
        }
        t.setStatus(STATUS_NEED_FIX);
        t.setCancelReason(reason);
        taskMapper.update(t);
    }

    // ==================== 样点 / 样线 ====================

    @Override
    public FieldSurveySite addSite(FieldSurveySite site) {
        FieldTask t = getById(site.getTaskId());
        // 计划点只能在草稿状态维护；发布后由计划快照锁定
        if (!STATUS_DRAFT.equals(t.getStatus())) {
            throw new BusinessException("仅草稿状态的任务可维护计划点，当前状态: " + t.getStatus());
        }
        if (site.getRequired() == null) site.setRequired(1);
        if (site.getMinPhoto() == null) site.setMinPhoto(1);
        if (site.getRadiusM() == null) site.setRadiusM(30);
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
        FieldTask t = getById(taskId);
        FieldWorkArea area = areaMapper.selectById(t.getAreaId());
        if (area == null || area.getCenterLng() == null || area.getCenterLat() == null) {
            // 无中心点数据：返回 true（允许签到）
            return true;
        }
        double dist = haversineM(lng, lat, area.getCenterLng(), area.getCenterLat());
        return dist <= 5000;
    }

    // ==================== 我的任务 / 观察记录 ====================

    @Override
    public PageInfo<FieldTask> listMyTasks(Integer userId, String status, int pageNum, int pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        List<FieldTask> list = taskMapper.selectList(null, null, userId, status);
        return new PageInfo<>(list);
    }

    @Override
    public BizObservation submitObservation(Integer taskId, Integer userId, BigDecimal lng, BigDecimal lat,
                                            Integer speciesId, String tentativeName, String description) {
        FieldTask task = taskMapper.selectById(taskId);
        if (task == null) {
            throw new BusinessException("任务不存在");
        }
        BizObservation obs = new BizObservation();
        obs.setTaskId(taskId);
        obs.setObserverId(userId);
        // org_id 不在 field_task 表，通过关联的 field_project 取
        FieldProject project = projectMapper.selectById(task.getProjectId());
        if (project != null) obs.setOrgId(project.getOrgId());
        obs.setAreaId(task.getAreaId());
        obs.setLng(lng);
        obs.setLat(lat);
        obs.setSpeciesId(speciesId);
        obs.setTentativeName(tentativeName);
        obs.setDescription(description);
        obs.setAuditStatus(0);
        obs.setDeletedFlag(0);
        obs.setLocSource("MANUAL");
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
    public List<FieldTask> listForExport(Integer orgId, Integer executorId, String status) {
        List<FieldTask> list = taskMapper.selectList(null, null, executorId, status);
        if (orgId != null) {
            list.removeIf(t -> {
                FieldProject p = projectMapper.selectById(t.getProjectId());
                return p == null || !orgId.equals(p.getOrgId());
            });
        }
        return list;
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
    public List<BizObservation> listObservationsForExport(Integer taskId, Integer orgId) {
        return obsMapper.selectList(null, orgId, taskId, null, null);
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
        // CSV 安全：引号包裹 + 转义内部引号
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }
}
