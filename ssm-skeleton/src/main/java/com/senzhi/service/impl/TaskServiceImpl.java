package com.senzhi.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.senzhi.common.result.BatchResult;
import com.senzhi.common.result.BusinessException;
import com.senzhi.entity.*;
import com.senzhi.mapper.*;
import com.senzhi.service.TaskService;
import com.senzhi.service.NotificationService;
import com.senzhi.service.SampleService;
import com.senzhi.service.SysUserRoleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.OutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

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

    /** 定位精度阈值（米）：超出该值视为精度不足，要求手工补位并留痕 */
    private static final double GPS_ACCURACY_LIMIT_M = 50.0;

    /** 手工补位原因最少字数 */
    private static final int MANUAL_REASON_MIN = 5;

    @Autowired private FieldTaskMapper taskMapper;
    @Autowired private FieldSurveySiteMapper siteMapper;
    @Autowired private FieldDroneFlightMapper flightMapper;
    @Autowired private FieldProjectMapper projectMapper;
    @Autowired private FieldWorkAreaMapper areaMapper;
    @Autowired private BizObservationMapper obsMapper;
    @Autowired private NotificationService notificationService;
    @Autowired private OrgMemberMapper memberMapper;
    @Autowired private SysUserRoleService userRoleService;
    @Autowired private SampleService sampleService;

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
        if ("GROUND".equals(t.getExecMethod())) {
            boolean hasValidPoint = false;
            for (FieldSurveySite site : siteMapper.selectList(taskId, null, null)) {
                if (!"TRANSECT_LINE".equals(site.getSiteType()) && site.getLng() != null && site.getLat() != null) {
                    hasValidPoint = true;
                    break;
                }
            }
            if (!hasValidPoint) throw new BusinessException("地面走查任务发布前至少需要一个有效计划点位");
        }
        t.setStatus(STATUS_TO_ACCEPT);
        taskMapper.update(t);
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

    @Override
    public Map<String, Object> locate(Integer taskId, BigDecimal lng, BigDecimal lat) {
        validateCoordinate(lng, lat);
        FieldTask t = getById(taskId);
        List<FieldSurveySite> sites = siteMapper.selectList(taskId, null, null);
        Map<String, Object> m = new java.util.LinkedHashMap<String, Object>();
        m.put("inRange", checkGps(taskId, lng, lat));
        m.put("accuracyLimit", GPS_ACCURACY_LIMIT_M);
        m.put("siteCount", sites.size());
        String nearestName = null;
        Double nearestDistance = null;
        Integer nearestRadius = null;
        for (FieldSurveySite site : sites) {
            if (site.getLng() == null || site.getLat() == null) continue;
            double d = haversineM(lng, lat, site.getLng(), site.getLat());
            if (nearestDistance == null || d < nearestDistance) {
                nearestDistance = d;
                nearestName = site.getName();
                nearestRadius = site.getRadiusM();
            }
        }
        if (nearestName != null) {
            m.put("nearestSiteName", nearestName);
            m.put("nearestDistance", Math.round(nearestDistance * 10) / 10.0);
            m.put("nearestRadius", nearestRadius);
            m.put("insideRadius", nearestRadius != null && nearestDistance <= nearestRadius
                    || nearestRadius == null && nearestDistance <= 30);
        }
        return m;
    }

    @Override
    public BatchResult attachFiles(Integer obsId, List<Integer> fileIds, SysUser user) {
        if (user == null) throw new BusinessException(401, "未登录");
        BizObservation obs = obsMapper.selectById(obsId);
        if (obs == null) throw new BusinessException(404, "观察记录不存在");
        if (!user.getUserId().equals(obs.getObserverId()) && !isAdmin(user.getUserId())) {
            throw new BusinessException(403, "只能为自己的观察记录补充附件");
        }
        FieldTask task = obs.getTaskId() == null ? null : taskMapper.selectById(obs.getTaskId());
        BatchResult result = new BatchResult();
        if (fileIds == null) return result;
        for (Integer fileId : fileIds) {
            if (fileId == null) continue;
            try {
                Integer sampleId = sampleService.save(fileId, obs.getSpeciesId(), null,
                        task == null ? null : task.getAreaId(), obs.getObsId(), null,
                        obs.getOrgId(), user);
                if (sampleId == null) {
                    result.fail(fileId, "样本未生成");
                } else {
                    result.success();
                }
            } catch (RuntimeException e) {
                result.fail(fileId, e.getMessage() == null ? "附件保存失败" : e.getMessage());
            }
        }
        return result;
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
    public BizObservation submitObservation(Integer taskId, SysUser user, BizObservation input, List<Integer> fileIds) {
        if (user == null) throw new BusinessException(401, "未登录");
        FieldTask task = getById(taskId);
        requireExecutor(task, user.getUserId());
        String cur = task.getStatus();
        if (!STATUS_IN_PROGRESS.equals(cur) && !STATUS_NEED_FIX.equals(cur)) {
            throw new BusinessException("只有进行中或需补正的任务可以提交观察，当前状态：" + cur);
        }
        if (input == null) throw new BusinessException("观察内容不能为空");

        // 任务版本核对：执行端必须基于最新计划采集
        Integer expectedVersion = task.getPlanVersion() == null ? 1 : task.getPlanVersion();
        if (input.getTaskVersion() != null && !expectedVersion.equals(input.getTaskVersion())) {
            throw new BusinessException("任务计划已更新为第 " + expectedVersion
                    + " 版，请刷新页面后按最新点位重新采集");
        }

        validateCoordinate(input.getLng(), input.getLat());

        String locSource = input.getLocSource();
        if (locSource == null || locSource.trim().isEmpty()) locSource = "MANUAL";
        locSource = locSource.trim().toUpperCase();
        if (!Arrays.asList("GPS", "MANUAL", "MAP", "SIMULATED").contains(locSource)) {
            throw new BusinessException("位置来源不正确，只能是 GPS / MANUAL / MAP / SIMULATED");
        }

        // 精度判定：GPS 精度不足不允许直接入库，须走手工补位
        BigDecimal precision = input.getLocPrecision();
        if ("GPS".equals(locSource) && precision != null
                && precision.doubleValue() > GPS_ACCURACY_LIMIT_M) {
            throw new BusinessException("定位精度约 " + precision.setScale(1, java.math.RoundingMode.HALF_UP)
                    + " 米，超过 " + (int) GPS_ACCURACY_LIMIT_M + " 米阈值；请改用地图取点或手工补位，并填写补位原因");
        }

        // 手工补位留痕：原因必填，原始坐标与修正坐标分开保存
        String manualReason = input.getManualReason() == null ? null : input.getManualReason().trim();
        boolean manual = "MANUAL".equals(locSource) || "MAP".equals(locSource);
        if (manual) {
            if (manualReason == null || manualReason.length() < MANUAL_REASON_MIN) {
                throw new BusinessException("手工补位须说明原因（不少于 " + MANUAL_REASON_MIN + " 个字）");
            }
            if (input.getRawLng() != null || input.getRawLat() != null) {
                validateCoordinate(input.getRawLng(), input.getRawLat());
            }
        }

        if (input.getQuantity() != null && (input.getQuantity() < 0 || input.getQuantity() > 9999)) {
            throw new BusinessException("数量须为 0-9999 的整数");
        }
        if (input.getHabitat() != null && input.getHabitat().length() > 255) {
            throw new BusinessException("生境描述不超过 255 个字");
        }
        if (input.getBehavior() != null && input.getBehavior().length() > 500) {
            throw new BusinessException("行为描述不超过 500 个字");
        }
        if (manualReason != null && manualReason.length() > 500) {
            throw new BusinessException("补位原因不超过 500 个字");
        }
        if (input.getDescription() != null && input.getDescription().length() > 2000) {
            throw new BusinessException("观察说明不超过 2000 个字");
        }

        // 范围与到达半径核验
        if (!checkGps(taskId, input.getLng(), input.getLat())) {
            throw new BusinessException("当前位置不在作业区或所选点位的到达半径内，请靠近计划点后重试（草稿已保留）");
        }
        Integer siteId = input.getSiteId();
        if (siteId != null) {
            FieldSurveySite site = siteMapper.selectById(siteId);
            if (site == null || !taskId.equals(site.getTaskId())) throw new BusinessException("点位与任务不匹配");
            if (site.getLat() == null || site.getLng() == null) {
                throw new BusinessException("该点位为样线资料，没有单点坐标，不能作为到点核验依据");
            }
        }

        BizObservation obs = new BizObservation();
        obs.setTaskId(taskId);
        obs.setObserverId(user.getUserId());
        FieldProject project = projectMapper.selectById(task.getProjectId());
        if (project != null) obs.setOrgId(project.getOrgId());
        obs.setAreaId(task.getAreaId());
        obs.setSiteId(siteId);
        obs.setTaskVersion(expectedVersion);
        obs.setLng(input.getLng());
        obs.setLat(input.getLat());
        obs.setRawLng(input.getRawLng());
        obs.setRawLat(input.getRawLat());
        obs.setSpeciesId(input.getSpeciesId());
        obs.setTentativeName(input.getTentativeName());
        obs.setQuantity(input.getQuantity());
        obs.setHabitat(input.getHabitat());
        obs.setBehavior(input.getBehavior());
        obs.setDescription(input.getDescription());
        obs.setLocSource(locSource);
        obs.setLocPrecision(precision);
        obs.setManualReason(manual ? manualReason : null);
        obs.setFixStatus(manual ? 1 : 0);
        obs.setObsDate(input.getObsDate() == null ? java.time.LocalDate.now() : input.getObsDate());
        obs.setAuditStatus(0);
        obs.setDeletedFlag(0);
        obs.setCreatedAt(LocalDateTime.now());
        obs.setPublicScope("PRIVATE");
        obsMapper.insert(obs);

        // 附件转样本并关联观察：逐项处理，失败不阻断观察入库，由前端补传
        if (fileIds != null) {
            for (Integer fileId : fileIds) {
                if (fileId == null) continue;
                try {
                    sampleService.save(fileId, obs.getSpeciesId(), null, task.getAreaId(),
                            obs.getObsId(), null, obs.getOrgId(), user);
                } catch (RuntimeException ignored) {
                    // 记录在 attachFiles 补传时反馈具体原因
                }
            }
        }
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
