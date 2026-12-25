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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 野外调查任务全流程 Service 实现 */
// 职责：TaskService 的实现，也是本系统最大的业务类。覆盖任务建/改/删、发布与计划快照、分派、接单流转、样点维护、到点核验、异常审批、无人机架次、验收、观察采集与导出。
// 调用方：TaskController、TaskPlanController、TaskExceptionController、ExportController、OverviewStatsService；依赖：FieldTask、FieldSurveySite、计划快照/分派/异常/验收/架次/观察等 Mapper，以及 NotificationService、SampleService、OrgMemberMapper、SysUserRoleService。
// 关键规则：类上有 @Transactional，所有写方法在同一事务内完成；任务状态机 DRAFT→TO_ACCEPT→TO_START→IN_PROGRESS→TO_ACCEPTANCE→COMPLETED（NEED_FIX 返工、CANCELLED 取消）；发布时冻结计划快照并升版，之后改点位必须 reopenPlan；权限分三档（管理员/本单位管理者/本人）。
// 作者：森知团队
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
    // 7 号模块新增：分区、计划快照、计划点
    @Autowired private FieldSubAreaMapper subAreaMapper;
    @Autowired private FieldTaskPlanSnapshotMapper snapshotMapper;
    @Autowired private FieldTaskPlanPointMapper planPointMapper;
    @Autowired private BizObservationMapper obsMapper;
    // 7 号模块新增：附件、分派、异常、验收
    @Autowired private BizFileMapper fileMapper;
    @Autowired private FieldTaskAssignmentMapper assignmentMapper;
    @Autowired private FieldTaskExceptionMapper exceptionMapper;
    @Autowired private FieldTaskAcceptanceMapper acceptanceMapper;
    @Autowired private NotificationService notificationService;
    @Autowired private OrgMemberMapper memberMapper;
    @Autowired private SysUserRoleService userRoleService;
    @Autowired private SampleService sampleService;

    // ==================== 基础 CRUD ====================

    @Override
    // 关键步骤：1. 校验项目存在且操作者是该项目所属单位的管理者；2. 校验作业区存在未删除、与项目同单位、分区归属正确；
    // 3. 校验任务编号与执行方式必填；4. 补默认值（FULL_AREA、planVersion=1、priority=2、status=DRAFT）后插入。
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
        validateSubArea(area.getAreaId(), task.getSubAreaId());
        if (task.getExecutorId() != null) {
            requireWorkerExecutor(project.getOrgId(), task.getExecutorId());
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
    // 关键步骤：1. 纠正每页条数并分页；2. 单位过滤下推到 SQL 的 EXISTS 子查询，保证 PageInfo.total 与实际结果一致。
    public PageInfo<FieldTask> list(Integer orgId, Integer executorId, String status,
                                    int pageNum, int pageSize) {
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        // 单位过滤下推到 SQL（EXISTS 子查询），保证 total 与实际结果一致
        List<FieldTask> list = taskMapper.selectListByOrg(executorId, status, orgId);
        return new PageInfo<FieldTask>(list);
    }

    @Override
    // 关键步骤：1. 判断是否管理员/单位管理者；2. 非管理者则强制把 executorId 改成自己（只能看自己的任务）；
    // 3. 分页后调用 selectAccessibleList，由 SQL 再按单位与角色裁剪。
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
    // 查任务并做存在性兜底，不存在抛"任务不存在"。
    public FieldTask getById(Integer taskId) {
        FieldTask t = taskMapper.selectById(taskId);
        if (t == null) {
            throw new BusinessException("任务不存在");
        }
        return t;
    }

    @Override
    // 关键步骤：1. 取原任务并校验管理权限；2. 仅 DRAFT 可改（已发布的要先 reopenPlan）；3. 校验分区归属；
    // 4. 更新主表（不允许改 projectId/areaId 等核心关联）；5. 分区单独更新，支持改回"不分区"。
    public void update(FieldTask task, Integer userId) {
        FieldTask existing = getById(task.getTaskId());
        checkTaskAccess(existing.getTaskId(), userId, true);
        if (!STATUS_DRAFT.equals(existing.getStatus())) {
            throw new BusinessException("仅 DRAFT 状态的任务可修改，当前状态: " + existing.getStatus());
        }
        if (task.getExecutorId() != null) {
            FieldProject project = projectMapper.selectById(existing.getProjectId());
            if (project == null) throw new BusinessException("任务所属项目不存在");
            requireWorkerExecutor(project.getOrgId(), task.getExecutorId());
        }
        validateSubArea(existing.getAreaId(), task.getSubAreaId());
        // 不允许修改 projectId/areaId 等核心关联字段
        taskMapper.update(task);
        // 分区单独更新，允许从“有分区”改回“不分区”
        taskMapper.updateSubArea(task.getTaskId(), task.getSubAreaId());
    }

    // ==================== 状态流转 ====================

    /**
     * 发布任务：校验作业区和计划点，生成计划快照，状态改为待接收。
     */
    // 关键步骤：1. 校验状态（DRAFT/TO_ACCEPT）、作业区已启用且有边界、起止时间不倒挂；2. 校验分区归属；
    // 3. 逐个校验计划点（类型、经纬度范围、到达半径 30–300m、最低照片数 0–20）；4. 按执行方式校验（GROUND 要有点位，DRONE 要有起降点+样线）；
    // 5. 若该版本已有快照则自动升版；6. 写快照头（冻结边界/范围/材料要求）；7. 复制计划点到快照明细；8. 回写任务版本号与状态 TO_ACCEPT。
    @Override
    public void publish(Integer taskId, Integer operatorId) {
        FieldTask t = getById(taskId);
        checkTaskAccess(taskId, operatorId, true);
        if (t.getExecutorId() != null) {
            FieldProject project = projectMapper.selectById(t.getProjectId());
            if (project == null) throw new BusinessException("任务所属项目不存在");
            requireWorkerExecutor(project.getOrgId(), t.getExecutorId());
        }
        String cur = t.getStatus();
        // 1. 发布前基础校验：只有草稿/待接收能发布；作业区必须启用且有边界；起止时间不能倒挂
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

        // 2. 分区校验：选了分区时，分区必须存在且属于当前作业区
        FieldSubArea subArea = null;
        if (t.getSubAreaId() != null) {
            validateSubArea(t.getAreaId(), t.getSubAreaId());
            subArea = subAreaMapper.selectById(t.getSubAreaId());
        }

        // 3. 计划点校验：至少 1 个计划点；逐个检查类型、坐标范围和点位参数
        List<FieldSurveySite> sites = siteMapper.selectList(taskId, null, null);
        if (sites.isEmpty()) {
            throw new BusinessException("发布失败：任务至少需要 1 个计划点或起降点/样线");
        }
        boolean hasValidPoint = false;
        boolean hasTakeoff = false;
        boolean hasTransect = false;
        for (FieldSurveySite site : sites) {
            // 3.1 计划点必须有类型，并统计是否包含起降点、样线和有效坐标点
            if (site.getSiteType() == null || site.getSiteType().trim().isEmpty()) {
                throw new BusinessException("发布失败：计划点 [" + site.getName() + "] 未设置类型");
            }
            if ("TAKEOFF".equals(site.getSiteType())) {
                if (site.getLng() == null || site.getLat() == null) {
                    throw new BusinessException("发布失败：无人机起飞点 [" + site.getName() + "] 必须填写经纬度");
                }
                hasTakeoff = true;
            }
            if ("TRANSECT_LINE".equals(site.getSiteType())) hasTransect = true;
            boolean pointLike = !"TRANSECT_LINE".equals(site.getSiteType());
            if (pointLike && site.getLng() != null && site.getLat() != null) {
                hasValidPoint = true;
            }
            // 3.2 经纬度范围校验：经度 ±180°，纬度 ±90°
            if (site.getLng() != null
                    && (site.getLng().doubleValue() < -180 || site.getLng().doubleValue() > 180)) {
                throw new BusinessException("发布失败：计划点 [" + site.getName() + "] 经度超出 ±180°");
            }
            if (site.getLat() != null
                    && (site.getLat().doubleValue() < -90 || site.getLat().doubleValue() > 90)) {
                throw new BusinessException("发布失败：计划点 [" + site.getName() + "] 纬度超出 ±90°");
            }
            // 3.3 点位参数校验：到达半径 30–300 米，最低照片数 0–20 张
            if (pointLike && site.getRadiusM() != null
                    && (site.getRadiusM() < 30 || site.getRadiusM() > 300)) {
                throw new BusinessException("发布失败：计划点 [" + site.getName() + "] 到达半径应在 30–300 米");
            }
            if (pointLike && site.getMinPhoto() != null
                    && (site.getMinPhoto() < 0 || site.getMinPhoto() > 20)) {
                throw new BusinessException("发布失败：计划点 [" + site.getName() + "] 最低照片数应在 0–20 张");
            }
        }
        // 4. 按执行方式校验：地面任务至少 1 个有效点位；无人机任务必须有起降点和样线
        if ("GROUND".equals(t.getExecMethod())) {
            if (!hasValidPoint) throw new BusinessException("地面走查任务发布前至少需要一个有效计划点位");
        } else if ("DRONE".equals(t.getExecMethod())) {
            if (!hasTakeoff) throw new BusinessException("无人机任务发布前需要设置起降点（TAKEOFF）");
            if (!hasTransect) throw new BusinessException("无人机任务发布前需要设置至少 1 条样线（TRANSECT_LINE）");
        } else {
            throw new BusinessException("发布失败：执行方式未知 [" + t.getExecMethod() + "]");
        }

        // 5. 计划版本：同一版本已发布过就自动升版，重新生成一份新快照
        int version = t.getPlanVersion() == null ? 1 : t.getPlanVersion();
        if (snapshotMapper.selectByTaskVersion(taskId, version) != null) {
            version++;
        }

        // 6. 保存计划快照：把发布时的作业区边界、范围、执行方式等冻结下来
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

        // 7. 复制计划点到快照明细：发布后原计划点再改，验收仍按这份快照执行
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

        // 8. 回写任务：记录新版本号，状态改为待接收
        t.setPlanVersion(version);
        t.setStatus(STATUS_TO_ACCEPT);
        taskMapper.update(t);
    }

    /**
     * 重开计划：已发布但尚未开始执行的任务退回草稿。
     * 再次发布时 publish() 检测到当前版本已有快照，会自动升版并生成新快照。
     */
    // 关键步骤：1. 取任务并校验管理权限；2. 只有 TO_ACCEPT（还没人接单/开始）才允许退回；3. 状态改回 DRAFT。
    @Override
    public void reopenPlan(Integer taskId, Integer userId) {
        FieldTask t = getById(taskId);
        checkTaskAccess(taskId, userId, true);
        if (!STATUS_TO_ACCEPT.equals(t.getStatus())) {
            throw new BusinessException("只有待接收任务可以重开计划，当前状态: " + t.getStatus());
        }
        t.setStatus(STATUS_DRAFT);
        taskMapper.update(t);
    }

    /** 查询任务最新一次发布的计划快照。 */
    // 简单委托：直接按任务查最新一版快照，未发布过时返回 null。
    @Override
    public FieldTaskPlanSnapshot getLatestPlan(Integer taskId) {
        return snapshotMapper.selectLatestByTask(taskId);
    }

    /** 查询某个计划快照下的所有计划点。 */
    // snapshotId 为空时返回空列表（而不是抛异常），方便前端首屏渲染未发布任务。
    @Override
    public List<FieldTaskPlanPoint> listPlanPoints(Integer snapshotId) {
        if (snapshotId == null) {
            return java.util.Collections.emptyList();
        }
        return planPointMapper.selectBySnapshotId(snapshotId);
    }

    @Override
    // 关键步骤：1. 校验操作人权限（执行人自接单要求是本单位成员，管理员代接单要求单位管理者）；2. 校验执行人是本单位成员；
    // 3. 校验任务状态为 TO_ACCEPT；4. 状态改为 TO_START 并写入执行人；5. 通知执行人任务待开始。
    public void accept(Integer taskId, Integer executorId, Integer userId) {
        FieldTask t = getById(taskId);
        FieldProject project = projectMapper.selectById(t.getProjectId());
        if (project == null) throw new BusinessException("任务所属项目不存在");
        if (!isPureWorker(userId)) {
            throw new BusinessException(403, "只有纯作业人员（WORKER）账号可以接收任务");
        }
        if (executorId != null && !executorId.equals(userId)) {
            throw new BusinessException(403, "只能由本人接收任务");
        }
        requireWorkerExecutor(project.getOrgId(), userId);
        if (t.getExecutorId() != null && !t.getExecutorId().equals(userId)) {
            throw new BusinessException(403, "该任务未分派给当前账号");
        }
        if (!STATUS_TO_ACCEPT.equals(t.getStatus())) {
            throw new BusinessException("当前状态 [" + t.getStatus() + "] 不允许接单，需 TO_ACCEPT");
        }
        t.setStatus(STATUS_TO_START);
        t.setExecutorId(userId);
        taskMapper.update(t);

        // 站内通知：提醒执行人接收任务
        notificationService.send(userId,
                "您有新的野外任务待开始：" + t.getName(), "TASK", taskId);
    }

    @Override
    // 关键步骤：1. 校验当前用户就是该任务的执行人；2. 校验状态为 TO_START；3. 状态改为 IN_PROGRESS 并记录实际开始时间。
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
    // 关键步骤：1. 校验执行人身份与状态（IN_PROGRESS/NEED_FIX）；2. 至少要有一条观察记录；3. 逐个必到点检查是否有对应观察；
    // 4. 全部满足后状态改为 TO_ACCEPTANCE（等待验收）。
    public void submit(Integer taskId, Integer userId) {
        FieldTask t = getById(taskId);
        requireExecutor(t, userId);
        String cur = t.getStatus();
        if (!STATUS_IN_PROGRESS.equals(cur) && !STATUS_NEED_FIX.equals(cur)) {
            throw new BusinessException("当前状态 [" + cur + "] 不允许提交，需 IN_PROGRESS 或 NEED_FIX");
        }
        List<BizObservation> observations = obsMapper.selectList(null, null, taskId, null, null);
        List<FieldTaskException> approvedExceptions = exceptionMapper.selectByTaskId(taskId, "APPROVED");
        if (observations.isEmpty() && approvedExceptions.isEmpty()) {
            throw new BusinessException("至少提交一条现场观察或已批准异常后才能申请验收");
        }
        Set<Integer> approvedSites = new HashSet<Integer>();
        for (FieldTaskException e : approvedExceptions) {
            if (e.getSiteId() != null) approvedSites.add(e.getSiteId());
        }
        List<FieldSurveySite> sites = siteMapper.selectList(taskId, null, null);
        for (FieldSurveySite site : sites) {
            if ("TRANSECT_LINE".equals(site.getSiteType())) continue;
            if (site.getRequired() != null && site.getRequired() == 1) {
                if (approvedSites.contains(site.getSiteId())) continue;
                boolean reached = false;
                for (BizObservation observation : observations) {
                    if (site.getSiteId().equals(observation.getSiteId())) { reached = true; break; }
                }
                if (!reached) throw new BusinessException("必到点 " + site.getName() + " 尚无关联观察记录或已批准异常");
            }
        }
        t.setStatus(STATUS_TO_ACCEPTANCE);
        taskMapper.update(t);
    }

    @Override
    // 关键步骤：1. 校验管理权限；2. 已完成/已取消的终态任务不可取消；3. 状态置 CANCELLED 并记录取消原因。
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

    /** 验收通过：先检查成果，写 PASS 记录，任务改为已完成。 */
    // 关键步骤：1. 只有 TO_ACCEPTANCE 可验收；2. 先跑 buildAcceptanceCheck，缺必到点或照片不足则拼出问题清单直接拒绝；
    // 3. 通过则写 PASS 验收记录（含点数、异常数等依据）；4. 任务置 COMPLETED、记录结束时间并通知执行人。
    @Override
    public void acceptResult(Integer taskId, Integer userId) {
        FieldTask t = getById(taskId);
        checkTaskAccess(taskId, userId, true);
        // 1. 只有“待验收”状态的任务才能验收通过
        if (!STATUS_TO_ACCEPTANCE.equals(t.getStatus())) {
            throw new BusinessException("当前状态 [" + t.getStatus() + "] 不允许验收通过，需 TO_ACCEPTANCE");
        }
        // 2. 先跑验收检查：缺必到点或照片不足时，把所有问题拼成提示，拒绝通过
        Map<String, Object> check = buildAcceptanceCheck(taskId);
        if (!Boolean.TRUE.equals(check.get("pass"))) {
            List<String> issues = new ArrayList<String>();
            Object missing = check.get("missingRequired");
            Object shortages = check.get("photoShortfalls");
            if (missing instanceof List) {
                for (Object o : (List<?>) missing) issues.add("缺必到点：" + o);
            }
            if (shortages instanceof List) {
                for (Object o : (List<?>) shortages) issues.add("照片不足：" + o);
            }
            if (issues.isEmpty() && check.get("message") != null) {
                issues.add(String.valueOf(check.get("message")));
            }
            throw new BusinessException("验收未通过：" + String.join("；", issues));
        }
        // 3. 验收通过：写一条 PASS 验收记录，保留当时的点数、异常数等依据
        FieldTaskAcceptance acc = new FieldTaskAcceptance();
        acc.setTaskId(taskId);
        acc.setPlanVersion((Integer) check.get("planVersion"));
        acc.setResult("PASS");
        acc.setOperatorId(userId);
        acc.setRequiredPoints((Integer) check.get("requiredPoints"));
        acc.setVisitedPoints((Integer) check.get("visitedPoints"));
        acc.setApprovedExceptions((Integer) check.get("approvedExceptions"));
        acc.setMaterialOk(1);
        acceptanceMapper.insert(acc);

        // 4. 任务改为已完成，记录结束时间，并通知执行人
        t.setStatus(STATUS_COMPLETED);
        t.setEndTime(LocalDateTime.now());
        taskMapper.update(t);

        if (t.getExecutorId() != null) {
            notificationService.send(t.getExecutorId(),
                    "任务已通过验收：" + t.getName(), "TASK", taskId);
        }
    }

    /** 验收驳回：写 REJECT 记录，任务退回需补正。 */
    // 关键步骤：1. 只有 TO_ACCEPTANCE 可驳回，且必须填原因；2. 跑一次验收检查留作依据，写 REJECT 验收记录；
    // 3. 任务置 NEED_FIX 并记录退回原因；4. 通知执行人补正。
    @Override
    public void rejectResult(Integer taskId, String reason, Integer userId) {
        FieldTask t = getById(taskId);
        checkTaskAccess(taskId, userId, true);
        // 1. 只有“待验收”状态的任务才能驳回
        if (!STATUS_TO_ACCEPTANCE.equals(t.getStatus())) {
            throw new BusinessException("当前状态 [" + t.getStatus() + "] 不允许验收驳回，需 TO_ACCEPTANCE");
        }
        if (reason == null || reason.trim().isEmpty()) {
            throw new BusinessException("退回必须填写原因");
        }
        reason = reason.trim();
        // 2. 写一条 REJECT 验收记录，留下驳回原因和当时的验收数据
        Map<String, Object> check = buildAcceptanceCheck(taskId);
        FieldTaskAcceptance acc = new FieldTaskAcceptance();
        acc.setTaskId(taskId);
        acc.setPlanVersion((Integer) check.get("planVersion"));
        acc.setResult("REJECT");
        acc.setReason(reason);
        acc.setOperatorId(userId);
        acc.setRequiredPoints((Integer) check.get("requiredPoints"));
        acc.setVisitedPoints((Integer) check.get("visitedPoints"));
        acc.setApprovedExceptions((Integer) check.get("approvedExceptions"));
        acc.setMaterialOk(Boolean.TRUE.equals(check.get("materialOk")) ? 1 : 0);
        acceptanceMapper.insert(acc);

        // 3. 任务退回“需补正”，并通知执行人
        t.setStatus(STATUS_NEED_FIX);
        t.setCancelReason(reason);
        taskMapper.update(t);

        if (t.getExecutorId() != null) {
            notificationService.send(t.getExecutorId(),
                    "任务成果被退回，需补正：" + t.getName()
                            + (reason == null ? "" : "（" + reason + "）"), "TASK", taskId);
        }
    }

    // ==================== 分派 ====================

    /** 分派任务：记录分派历史，更新负责人/执行人并通知。 */
    // 关键步骤：1. 校验管理权限与状态（DRAFT/TO_ACCEPT）；2. 执行人必填，且执行人/负责人必须都是项目所属单位成员；
    // 3. 写一条分派历史并把任务上的负责人/执行人更新；4. 通知执行人。
    @Override
    public void assign(Integer taskId, Integer leaderId, Integer executorId, String note, Integer operatorId) {
        FieldTask t = getById(taskId);
        checkTaskAccess(taskId, operatorId, true);
        // 1. 权限和状态校验：只有管理员/单位负责人能分派，任务必须是草稿或待接收
        if (!STATUS_DRAFT.equals(t.getStatus()) && !STATUS_TO_ACCEPT.equals(t.getStatus())) {
            throw new BusinessException("只有草稿或待接收任务可以分派");
        }
        // 2. 执行人必须是项目所属单位的纯作业人员，负责人必须是单位成员
        if (executorId == null) throw new BusinessException("请选择执行人");
        FieldProject project = projectMapper.selectById(t.getProjectId());
        if (project == null) throw new BusinessException("任务所属项目不存在");
        requireWorkerExecutor(project.getOrgId(), executorId);
        if (leaderId != null) requireMember(project.getOrgId(), leaderId);
        // 3. 写一条分派历史，并更新任务当前的负责人/执行人
        FieldTaskAssignment a = new FieldTaskAssignment();
        a.setTaskId(taskId);
        a.setLeaderId(leaderId);
        a.setExecutorId(executorId);
        a.setAssignedBy(operatorId);
        a.setStatus("ASSIGNED");
        a.setNote(note);
        assignmentMapper.insert(a);
        t.setLeaderId(leaderId);
        t.setExecutorId(executorId);
        taskMapper.update(t);
        // 4. 给执行人发站内通知
        notificationService.send(executorId, "您被分派了野外任务：" + t.getName(), "TASK", taskId);
    }

    /** 查询任务的分派历史。 */
    // 先 getById 做一次存在性校验，再按任务查分派记录。
    @Override
    public List<FieldTaskAssignment> listAssignments(Integer taskId) {
        getById(taskId);
        return assignmentMapper.selectByTaskId(taskId);
    }

    @Override
    public List<OrgMember> listEligibleExecutors(Integer taskId, Integer operatorId) {
        FieldTask task = getById(taskId);
        checkTaskAccess(taskId, operatorId, true);
        FieldProject project = projectMapper.selectById(task.getProjectId());
        if (project == null) return java.util.Collections.emptyList();
        List<OrgMember> members = memberMapper.selectList(project.getOrgId(), null, 1);
        List<OrgMember> result = new ArrayList<OrgMember>();
        for (OrgMember member : members) {
            if (isPureWorker(member.getUserId())) result.add(member);
        }
        return result;
    }

    // ==================== 异常审批 ====================

    /** 执行人提交异常/补位申请。 */
    // 关键步骤：1. 校验当前用户是执行人且任务处于 IN_PROGRESS/NEED_FIX；2. 校验原因必填、关联点位属于本任务；
    // 3. 填了经纬度则校验范围；4. 写入 PENDING 状态的异常申请，等管理员审批。
    @Override
    public FieldTaskException submitException(Integer taskId, Integer siteId, Integer userId,
                                              String exceptionType, String reason,
                                              BigDecimal originalLng, BigDecimal originalLat,
                                              BigDecimal correctedLng, BigDecimal correctedLat) {
        FieldTask t = getById(taskId);
        requireExecutor(t, userId);
        // 1. 只有任务执行人能申请，且任务必须进行中或需补正
        if (!STATUS_IN_PROGRESS.equals(t.getStatus()) && !STATUS_NEED_FIX.equals(t.getStatus())) {
            throw new BusinessException("只有进行中或需补正的任务可以提交异常申请");
        }
        // 2. 补位原因必填；关联的计划点必须属于当前任务
        if (reason == null || reason.trim().isEmpty()) throw new BusinessException("请填写补位原因");
        if (siteId != null) {
            FieldSurveySite site = siteMapper.selectById(siteId);
            if (site == null || !taskId.equals(site.getTaskId())) {
                throw new BusinessException("异常申请关联的计划点不属于该任务");
            }
        }
        // 3. 填了经纬度就必须在合法范围内
        if (originalLng != null || originalLat != null) validateCoordinate(originalLng, originalLat);
        if (correctedLng != null || correctedLat != null) validateCoordinate(correctedLng, correctedLat);
        // 4. 写异常申请，状态 PENDING，等待管理员审批
        FieldTaskException ex = new FieldTaskException();
        ex.setTaskId(taskId);
        ex.setSiteId(siteId);
        ex.setExecutorId(userId);
        ex.setExceptionType(exceptionType == null || exceptionType.isEmpty()
                ? "LOCATION_REPAIR" : exceptionType);
        ex.setReason(reason.trim());
        ex.setOriginalLng(originalLng);
        ex.setOriginalLat(originalLat);
        ex.setCorrectedLng(correctedLng);
        ex.setCorrectedLat(correctedLat);
        ex.setStatus("PENDING");
        exceptionMapper.insert(ex);
        return ex;
    }

    /** 管理员审批异常申请。 */
    // 关键步骤：1. 查申请并校验该任务的管理权限，已处理的不能重复审批；2. 回写状态（APPROVED/REJECTED）、审批人、意见与时间；3. 通知执行人。
    @Override
    public void approveException(Integer exceptionId, boolean approved, String reason, Integer approverId) {
        // 1. 找到申请并校验管理权限；已处理的申请不能重复审批
        FieldTaskException ex = exceptionMapper.selectById(exceptionId);
        if (ex == null) throw new BusinessException("异常申请不存在");
        FieldTask t = getById(ex.getTaskId());
        checkTaskAccess(t.getTaskId(), approverId, true);
        if (!"PENDING".equals(ex.getStatus())) throw new BusinessException("该申请已处理，不能重复审批");
        // 2. 记录审批结果、审批人、审批时间和意见
        ex.setStatus(approved ? "APPROVED" : "REJECTED");
        ex.setApproverId(approverId);
        ex.setApproveReason(reason);
        ex.setApprovedAt(LocalDateTime.now());
        exceptionMapper.update(ex);
        // 3. 通知执行人审批结果
        notificationService.send(ex.getExecutorId(),
                "手工补位申请已" + (approved ? "批准" : "驳回") + "：" + t.getName(), "TASK", t.getTaskId());
    }

    /** 查询任务的异常申请列表。 */
    // 先做任务存在性校验，再按任务 + 可选状态查异常申请。
    @Override
    public List<FieldTaskException> listExceptions(Integer taskId, String status) {
        getById(taskId);
        return exceptionMapper.selectByTaskId(taskId, status);
    }

    // ==================== 验收检查 / 统计 ====================

    /** 验收前检查：返回缺必到点、照片不足等问题。 */
    // 先校验管理权限，再委托 buildAcceptanceCheck 计算，只读不落库。
    @Override
    public Map<String, Object> acceptanceCheck(Integer taskId, Integer userId) {
        checkTaskAccess(taskId, userId, true);
        return buildAcceptanceCheck(taskId);
    }

    /** 查询任务的验收历史（PASS/REJECT 记录）。 */
    // 只要求"能看这个任务"（manage=false），不要求管理权限。
    @Override
    public List<FieldTaskAcceptance> listAcceptances(Integer taskId, Integer userId) {
        checkTaskAccess(taskId, userId, false);
        return acceptanceMapper.selectByTaskId(taskId);
    }

    /** 验收检查核心：按快照逐点核对观察记录和照片数。 */
    // 关键步骤：1. 取最新快照与快照计划点（没有快照直接判定无法验收）；2. 取全部观察记录与已批准异常；
    // 3. 建两个集合标记"哪些点有观察/有批准异常"；4. 逐必到点判断覆盖率与照片数（用异常抵扣的视同到点）；5. 汇总 pass/缺项/照片不足等明细返回。
    private Map<String, Object> buildAcceptanceCheck(Integer taskId) {
        getById(taskId);
        // 1. 取最新计划快照和快照里的计划点；没有快照就无法验收
        FieldTaskPlanSnapshot snapshot = snapshotMapper.selectLatestByTask(taskId);
        List<FieldTaskPlanPoint> points = snapshot == null
                ? java.util.Collections.<FieldTaskPlanPoint>emptyList()
                : planPointMapper.selectBySnapshotId(snapshot.getSnapshotId());
        // 2. 取任务的全部观察记录，以及已批准的异常申请
        List<BizObservation> observations = obsMapper.selectList(null, null, taskId, null, null);
        List<FieldTaskException> approvedExceptions = exceptionMapper.selectByTaskId(taskId, "APPROVED");
        // 3. 建立两个集合：哪些点已有观察记录、哪些点已用异常抵扣
        Set<Integer> observedSites = new HashSet<Integer>();
        for (BizObservation o : observations) {
            if (o.getSiteId() != null) observedSites.add(o.getSiteId());
        }
        Set<Integer> exceptionSites = new HashSet<Integer>();
        for (FieldTaskException e : approvedExceptions) {
            if (e.getSiteId() != null) exceptionSites.add(e.getSiteId());
        }
        int required = 0;
        int visited = 0;
        List<String> missing = new ArrayList<String>();
        List<String> shortages = new ArrayList<String>();
        // 4. 逐个必到点检查：有没有被观察/异常覆盖，照片数是否达到最低要求
        for (FieldTaskPlanPoint p : points) {
            // 只统计必到点，样线不按点验收
            if (p.getRequired() == null || p.getRequired() != 1) continue;
            if ("TRANSECT_LINE".equals(p.getSiteType())) continue;
            required++;
            boolean exceptionOk = exceptionSites.contains(p.getSiteId());
            boolean covered = observedSites.contains(p.getSiteId()) || exceptionOk;
            // 没观察且没有批准异常：记为缺必到点
            if (!covered) {
                missing.add(p.getName());
                continue;
            }
            // 已批准异常抵扣：不要求照片
            if (exceptionOk) {
                visited++;
                continue;
            }
            if (p.getMinPhoto() == null || p.getMinPhoto() <= 0) {
                visited++;
                continue;
            }
            // 统计该点关联观察记录的照片数
            int photos = 0;
            for (BizObservation o : observations) {
                if (p.getSiteId() != null && p.getSiteId().equals(o.getSiteId())) {
                    photos += fileMapper.countByTargetAndType("OBSERVATION", o.getObsId(), "IMAGE");
                }
            }
            // 照片不足记录问题；达到要求算完成
            if (photos < p.getMinPhoto()) {
                shortages.add(p.getName() + "（需 " + p.getMinPhoto() + " 张，实际 " + photos + " 张）");
            } else {
                visited++;
            }
        }
        // 5. 汇总结果：pass 只有在“有快照 + 无缺必到点 + 无照片不足”时才为 true
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("pass", snapshot != null && missing.isEmpty() && shortages.isEmpty());
        m.put("snapshotId", snapshot == null ? null : snapshot.getSnapshotId());
        m.put("planVersion", snapshot == null ? null : snapshot.getPlanVersion());
        m.put("requiredPoints", required);
        m.put("visitedPoints", visited);
        m.put("approvedExceptions", approvedExceptions.size());
        m.put("missingRequired", missing);
        m.put("photoShortfalls", shortages);
        m.put("materialOk", shortages.isEmpty());
        if (snapshot == null) m.put("message", "任务没有计划快照，无法验收");
        return m;
    }

    /** 任务统计：按状态、作业区、日期汇总。 */
    // 关键步骤：1. 按作业区取任务，再在内存里按开始日期过滤；2. 初始化全部状态计数器（保证结果里每个状态都有值）；
    // 3. 逐任务累加状态数量、计划点数、已采集点数，并按作业区聚合总数/完成数；4. 组装总数、完成率、按作业区明细返回。
    @Override
    public Map<String, Object> taskStats(Integer areaId, String startDate, String endDate) {
        // 1. 先按作业区和日期范围筛选任务
        List<FieldTask> tasks = taskMapper.selectList(null, areaId, null, null);
        LocalDate start = parseDate(startDate);
        LocalDate end = parseDate(endDate);
        List<FieldTask> filtered = new ArrayList<FieldTask>();
        for (FieldTask t : tasks) {
            if (start == null && end == null) {
                filtered.add(t);
                continue;
            }
            if (t.getStartTime() == null) continue;
            LocalDate d = t.getStartTime().toLocalDate();
            if (start != null && d.isBefore(start)) continue;
            if (end != null && d.isAfter(end)) continue;
            filtered.add(t);
        }
        // 2. 初始化所有状态的计数器，保证返回结果里每个状态都有值
        Map<String, Integer> byStatus = new LinkedHashMap<String, Integer>();
        String[] all = {"DRAFT", "TO_ACCEPT", "TO_START", "IN_PROGRESS",
                "TO_ACCEPTANCE", "NEED_FIX", "COMPLETED", "CANCELLED"};
        for (String s : all) byStatus.put(s, 0);
        int planPoints = 0;
        Set<String> visited = new HashSet<String>();
        Map<Integer, int[]> areaAgg = new LinkedHashMap<Integer, int[]>();
        // 3. 逐任务统计：状态数量、计划点数、已采集点，并按作业区汇总
        for (FieldTask t : filtered) {
            byStatus.put(t.getStatus(), byStatus.getOrDefault(t.getStatus(), 0) + 1);
            FieldTaskPlanSnapshot snapshot = snapshotMapper.selectLatestByTask(t.getTaskId());
            if (snapshot != null && snapshot.getPointCount() != null) {
                planPoints += snapshot.getPointCount();
            }
            List<BizObservation> observations = obsMapper.selectList(null, null, t.getTaskId(), null, null);
            for (BizObservation o : observations) {
                if (o.getSiteId() != null) visited.add(t.getTaskId() + ":" + o.getSiteId());
            }
            int[] agg = areaAgg.get(t.getAreaId());
            if (agg == null) {
                agg = new int[]{0, 0};
                areaAgg.put(t.getAreaId(), agg);
            }
            agg[0]++;
            if (STATUS_COMPLETED.equals(t.getStatus())) agg[1]++;
        }
        List<Map<String, Object>> byArea = new ArrayList<Map<String, Object>>();
        for (Map.Entry<Integer, int[]> e : areaAgg.entrySet()) {
            FieldWorkArea area = areaMapper.selectById(e.getKey());
            Map<String, Object> row = new LinkedHashMap<String, Object>();
            row.put("areaId", e.getKey());
            row.put("areaName", area == null ? ("作业区#" + e.getKey()) : area.getName());
            row.put("total", e.getValue()[0]);
            row.put("completed", e.getValue()[1]);
            row.put("completionRate", e.getValue()[0] == 0 ? 0d : (double) e.getValue()[1] / e.getValue()[0]);
            byArea.add(row);
        }
        // 4. 组装返回结果：总数、各状态数量、完成率、按作业区明细
        int total = filtered.size();
        int completed = byStatus.get("COMPLETED");
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("total", total);
        result.put("byStatus", byStatus);
        result.put("completed", completed);
        result.put("inProgress", byStatus.get("IN_PROGRESS"));
        result.put("pendingAcceptance", byStatus.get("TO_ACCEPTANCE"));
        result.put("planPoints", planPoints);
        result.put("visitedPoints", visited.size());
        result.put("completionRate", total == 0 ? 0d : (double) completed / total);
        result.put("byArea", byArea);
        return result;
    }

    /** 解析 yyyy-MM-dd 日期，空值返回 null。 */
    // 格式不合法时抛业务异常并回显原始入参，便于前端定位。
    private LocalDate parseDate(String value) {
        if (value == null || value.trim().isEmpty()) return null;
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException e) {
            throw new BusinessException("日期格式应为 yyyy-MM-dd：" + value);
        }
    }

    /** 查询任务采集进度。 */
    // 先校验"能看这个任务"，再委托 buildCollectionStatus 逐点计算进度（只读）。
    @Override
    public Map<String, Object> collectionStatus(Integer taskId, Integer userId) {
        checkTaskAccess(taskId, userId, false);
        return buildCollectionStatus(taskId);
    }

    /** 登记无人机架次。 */
    // 关键步骤：1. 校验是无人机任务且未处于终态；2. 执行人本人或管理员可登记（其他人要求管理权限）；
    // 3. 校验架次编号必填、起止时间不倒挂；4. 补 taskId/操作人/创建时间后入库。
    @Override
    @Transactional(rollbackFor = Exception.class)
    public FieldDroneFlight addDroneFlight(Integer taskId, FieldDroneFlight flight, Integer userId) {
        FieldTask t = getById(taskId);
        // 1. 只有无人机任务能登记架次；已完成/已取消的任务不能再登记
        if (!"DRONE".equals(t.getExecMethod())) {
            throw new BusinessException("只有无人机任务可以登记架次");
        }
        if (STATUS_COMPLETED.equals(t.getStatus()) || STATUS_CANCELLED.equals(t.getStatus())) {
            throw new BusinessException("终态任务不能再登记架次");
        }
        // 2. 只有任务执行人本人（纯作业人员）可以登记
        requireExecutor(t, userId);
        // 3. 架次编号必填，开始时间不能晚于结束时间
        if (flight.getFlightNo() == null || flight.getFlightNo().trim().isEmpty()) {
            throw new BusinessException("架次编号不能为空");
        }
        if (flight.getStartedAt() != null && flight.getEndedAt() != null
                && flight.getStartedAt().isAfter(flight.getEndedAt())) {
            throw new BusinessException("架次开始时间不能晚于结束时间");
        }
        // 4. 补齐任务 ID、操作人和创建时间后入库
        flight.setTaskId(taskId);
        if (flight.getOperatorId() == null) flight.setOperatorId(userId);
        flight.setFlightNo(flight.getFlightNo().trim());
        flight.setCreatedAt(LocalDateTime.now());
        flightMapper.insert(flight);
        return flight;
    }

    /** 查询无人机架次列表。 */
    // 先做任务存在性校验与可见性校验，再查该任务下全部架次。
    @Override
    public List<FieldDroneFlight> listDroneFlights(Integer taskId, Integer userId) {
        getById(taskId);
        checkTaskAccess(taskId, userId, false);
        return flightMapper.selectList(taskId, null);
    }

    /** 修改无人机架次。 */
    // 关键步骤：1. 查原架次（不存在抛异常）并取所属任务；2. checkFlightEditable 校验可改；
    // 3. 未传的字段用原值补齐；4. 校验编号与起止时间；5. 强制 taskId 为原值后更新并回读最新数据。
    @Override
    @Transactional(rollbackFor = Exception.class)
    public FieldDroneFlight updateDroneFlight(Integer flightId, FieldDroneFlight flight, Integer userId) {
        FieldDroneFlight existing = flightMapper.selectById(flightId);
        if (existing == null) {
            throw new BusinessException("无人机架次不存在");
        }
        FieldTask t = getById(existing.getTaskId());
        checkFlightEditable(t, userId);
        if (flight.getFlightNo() == null) flight.setFlightNo(existing.getFlightNo());
        if (flight.getOperatorId() == null) flight.setOperatorId(existing.getOperatorId());
        if (flight.getFlightNo() == null || flight.getFlightNo().trim().isEmpty()) {
            throw new BusinessException("架次编号不能为空");
        }
        if (flight.getStartedAt() != null && flight.getEndedAt() != null
                && flight.getStartedAt().isAfter(flight.getEndedAt())) {
            throw new BusinessException("架次开始时间不能晚于结束时间");
        }
        flight.setFlightId(flightId);
        flight.setTaskId(existing.getTaskId());
        flight.setFlightNo(flight.getFlightNo().trim());
        flightMapper.update(flight);
        return flightMapper.selectById(flightId);
    }

    /** 删除无人机架次。 */
    // 查架次 → 取任务 → 校验可改 → 物理删除。
    @Override
    public void deleteDroneFlight(Integer flightId, Integer userId) {
        FieldDroneFlight existing = flightMapper.selectById(flightId);
        if (existing == null) {
            throw new BusinessException("无人机架次不存在");
        }
        FieldTask t = getById(existing.getTaskId());
        checkFlightEditable(t, userId);
        flightMapper.deleteById(flightId);
    }

    // 架次可编辑性校验：必须是无人机任务、不能是终态，且操作人是管理员/执行人本人/具备管理权限的人。
    private void checkFlightEditable(FieldTask t, Integer userId) {
        if (!"DRONE".equals(t.getExecMethod())) {
            throw new BusinessException("只有无人机任务可以管理架次");
        }
        if (STATUS_COMPLETED.equals(t.getStatus()) || STATUS_CANCELLED.equals(t.getStatus())) {
            throw new BusinessException("终态任务不能修改或删除架次");
        }
        requireExecutor(t, userId);
    }

    /** 采集进度核心：逐点计算观察、照片和异常抵扣情况。 */
    // 关键步骤：1. 取最新快照、计划点、观察记录、已批准异常；2. 建"已观察点/异常批准点"集合；
    // 3. 逐点算照片数、是否必到、是否达标，并组装每个点的明细行；4. 汇总必到数/到点数/照片不足清单与逐点明细。
    private Map<String, Object> buildCollectionStatus(Integer taskId) {
        // 1. 取最新计划快照、计划点、观察记录和已批准的异常
        FieldTaskPlanSnapshot snapshot = snapshotMapper.selectLatestByTask(taskId);
        List<FieldTaskPlanPoint> points = snapshot == null
                ? java.util.Collections.<FieldTaskPlanPoint>emptyList()
                : planPointMapper.selectBySnapshotId(snapshot.getSnapshotId());
        List<BizObservation> observations = obsMapper.selectList(null, null, taskId, null, null);
        List<FieldTaskException> approvedExceptions = exceptionMapper.selectByTaskId(taskId, "APPROVED");
        // 2. 建立“已观察点”和“异常已批准点”两个集合
        Set<Integer> observedSites = new HashSet<Integer>();
        for (BizObservation o : observations) {
            if (o.getSiteId() != null) observedSites.add(o.getSiteId());
        }
        Set<Integer> exceptionSites = new HashSet<Integer>();
        for (FieldTaskException e : approvedExceptions) {
            if (e.getSiteId() != null) exceptionSites.add(e.getSiteId());
        }
        List<Map<String, Object>> pointStatus = new ArrayList<Map<String, Object>>();
        int required = 0;
        int visited = 0;
        List<String> shortages = new ArrayList<String>();
        // 3. 逐点计算：是否必到、是否观察、照片数、异常抵扣、材料是否齐全
        for (FieldTaskPlanPoint p : points) {
            // 统计这个点关联观察记录的照片数
            int photos = 0;
            for (BizObservation o : observations) {
                if (p.getSiteId() != null && p.getSiteId().equals(o.getSiteId())) {
                    photos += fileMapper.countByTargetAndType("OBSERVATION", o.getObsId(), "IMAGE");
                }
            }
            boolean exceptionOk = exceptionSites.contains(p.getSiteId());
            boolean observed = observedSites.contains(p.getSiteId());
            // 必到点才计入应到数；样线不按点统计
            boolean isRequired = p.getRequired() != null && p.getRequired() == 1
                    && !"TRANSECT_LINE".equals(p.getSiteType());
            boolean photoOk = p.getMinPhoto() == null || p.getMinPhoto() <= 0 || photos >= p.getMinPhoto();
            // 已观察或异常批准都算到点；异常批准不要求照片
            if (isRequired) {
                required++;
                if (observed || exceptionOk) visited++;
                // 必到点必须“已观察且照片达标”，或“已批准异常抵扣”
                if (!exceptionOk && (!observed || !photoOk)) shortages.add(p.getName());
            }
            // 每个点的明细，前端进度条直接使用
            Map<String, Object> row = new LinkedHashMap<String, Object>();
            row.put("planPointId", p.getPlanPointId());
            row.put("siteId", p.getSiteId());
            row.put("name", p.getName());
            row.put("siteType", p.getSiteType());
            row.put("required", isRequired);
            row.put("observed", observed);
            row.put("photoCount", photos);
            row.put("minPhoto", p.getMinPhoto());
            row.put("approvedException", exceptionOk);
            row.put("materialOk", !isRequired || exceptionOk || (observed && photoOk));
            pointStatus.add(row);
        }
        // 4. 汇总总点数、已访问数、照片不足清单和逐点明细
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("pass", snapshot != null && shortages.isEmpty());
        result.put("snapshotId", snapshot == null ? null : snapshot.getSnapshotId());
        result.put("planVersion", snapshot == null ? null : snapshot.getPlanVersion());
        result.put("requiredPoints", required);
        result.put("visitedPoints", visited);
        result.put("approvedExceptions", approvedExceptions.size());
        result.put("photoShortfalls", shortages);
        result.put("points", pointStatus);
        return result;
    }

    // ==================== 样点 / 样线 ====================

    @Override
    // 关键步骤：1. 取任务并校验管理权限；2. 仅 DRAFT 可加点位；3. 补默认值（必到、最低 1 张、半径 30m、类型 POINT、序号顺延）；
    // 4. 校验点位字段后插入。
    public FieldSurveySite addSite(FieldSurveySite site, Integer userId) {
        FieldTask t = getById(site.getTaskId());
        checkTaskAccess(t.getTaskId(), userId, true);
        // 草稿或已取消不允许添加样点
        if (!STATUS_DRAFT.equals(t.getStatus())) {
            throw new BusinessException("当前任务状态不允许添加样点");
        }
        if (site.getRequired() == null) site.setRequired(1);
        if (site.getMinPhoto() == null) site.setMinPhoto(1);
        if (site.getRadiusM() == null) site.setRadiusM(30);
        if (site.getSiteType() == null) site.setSiteType("POINT");
        if (site.getSurveyOrder() == null) {
            site.setSurveyOrder(siteMapper.selectList(t.getTaskId(), null, null).size() + 1);
        }
        validateSiteFields(site);
        siteMapper.insert(site);
        return site;
    }

    @Override
    // 关键步骤：1. 校验点位存在且属于目标任务；2. 校验管理权限与 DRAFT 状态；3. 未传字段用原值补齐（避免动态 SQL 只改一半）；
    // 4. 校验字段后更新并回读。
    public FieldSurveySite updateSite(FieldSurveySite site, Integer userId) {
        if (site == null || site.getSiteId() == null) {
            throw new BusinessException("缺少点位 ID");
        }
        FieldSurveySite existing = siteMapper.selectById(site.getSiteId());
        if (existing == null) {
            throw new BusinessException("计划点位不存在");
        }
        if (site.getTaskId() != null && !site.getTaskId().equals(existing.getTaskId())) {
            throw new BusinessException("点位不属于当前任务");
        }
        FieldTask t = getById(existing.getTaskId());
        checkTaskAccess(t.getTaskId(), userId, true);
        if (!STATUS_DRAFT.equals(t.getStatus())) {
            throw new BusinessException("仅草稿任务可以修改计划点位，当前状态: " + t.getStatus());
        }
        // 用原值补齐未传字段，避免动态 SQL 跳过字段造成“改一半”
        site.setTaskId(existing.getTaskId());
        if (site.getName() == null) site.setName(existing.getName());
        if (site.getSiteType() == null) site.setSiteType(existing.getSiteType());
        if (site.getLng() == null) site.setLng(existing.getLng());
        if (site.getLat() == null) site.setLat(existing.getLat());
        if (site.getRadiusM() == null) site.setRadiusM(existing.getRadiusM());
        if (site.getMinPhoto() == null) site.setMinPhoto(existing.getMinPhoto());
        if (site.getRequired() == null) site.setRequired(existing.getRequired());
        if (site.getSurveyOrder() == null) site.setSurveyOrder(existing.getSurveyOrder());
        if (site.getNote() == null) site.setNote(existing.getNote());
        validateSiteFields(site);
        siteMapper.update(site);
        return siteMapper.selectById(site.getSiteId());
    }

    @Override
    // 关键步骤：1. 查点位；2. 取任务并校验管理权限；3. 仅 DRAFT 可删点位；4. 物理删除。
    public void deleteSite(Integer siteId, Integer userId) {
        FieldSurveySite existing = siteMapper.selectById(siteId);
        if (existing == null) {
            throw new BusinessException("计划点位不存在");
        }
        FieldTask t = getById(existing.getTaskId());
        checkTaskAccess(t.getTaskId(), userId, true);
        if (!STATUS_DRAFT.equals(t.getStatus())) {
            throw new BusinessException("仅草稿任务可以删除计划点位，当前状态: " + t.getStatus());
        }
        siteMapper.deleteById(siteId);
    }

    @Override
    // 简单委托：查任务下全部样点/样线（keyword、status 不过滤）。
    public List<FieldSurveySite> listSites(Integer taskId) {
        return siteMapper.selectList(taskId, null, null);
    }

    /** 计划点位的公共校验：坐标、名称、半径、照片数、顺序和必到规则。 */
    // 实现要点：类型只能是 POINT/SAMPLE_POINT/TAKEOFF/TRANSECT_LINE；样线允许不填单点坐标；必到点至少 1 张照片；半径 30–300m、照片数 0–20、顺序 1–999。
    private void validateSiteFields(FieldSurveySite site) {
        if (site.getSiteType() == null) site.setSiteType("POINT");
        if (!"POINT".equals(site.getSiteType()) && !"SAMPLE_POINT".equals(site.getSiteType())
                && !"TAKEOFF".equals(site.getSiteType()) && !"TRANSECT_LINE".equals(site.getSiteType())) {
            throw new BusinessException("点位类型不正确");
        }
        boolean line = "TRANSECT_LINE".equals(site.getSiteType());
        // 样线可以只保存资料、不带单点坐标；有点位/点类型必须有合法坐标。
        if (!line || site.getLng() != null || site.getLat() != null) {
            validateCoordinate(site.getLng(), site.getLat());
        }
        if (site.getName() == null || site.getName().trim().isEmpty()) {
            throw new BusinessException("点位名称不能为空");
        }
        if (!line && (site.getRadiusM() == null || site.getRadiusM() < 30 || site.getRadiusM() > 300)) {
            throw new BusinessException("到达半径须为 30-300 米");
        }
        if (site.getMinPhoto() == null || site.getMinPhoto() < 0 || site.getMinPhoto() > 20) {
            throw new BusinessException("最低照片数须为 0-20 张");
        }
        if (!line && site.getRequired() != null && site.getRequired() == 1 && site.getMinPhoto() < 1) {
            throw new BusinessException("必到点至少需要 1 张照片");
        }
        if (site.getSurveyOrder() == null || site.getSurveyOrder() < 1 || site.getSurveyOrder() > 999) {
            throw new BusinessException("点位顺序须为 1-999 的整数");
        }
    }

    // ==================== GPS 校验 ====================

    // Haversine 公式算两点球面距离（米）：把经纬度转弧度后代入公式，用于到点半径与作业区范围判定。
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
    // 简单封装：调用 verifyPoint 取 inRange 结果（作业区内 且 命中某计划点到达半径）。
    public boolean checkGps(Integer taskId, BigDecimal lng, BigDecimal lat) {
        return Boolean.TRUE.equals(verifyPoint(taskId, null, lng, lat, null, null, null).get("inRange"));
    }

    @Override
    // 关键步骤：1. 校验坐标合法，必要时校验任务可见性；2. 算坐标到作业区中心的距离（5km 内算在范围内）；
    // 3. 指定了 siteId 就算到该点的距离与半径，否则遍历所有点位找最近点并判断是否命中任一到达半径；
    // 4. 再叠加计划版本是否一致、定位精度是否达标、是否执行人本人，统一放进 Map 返回给前端展示。
    public Map<String, Object> verifyPoint(Integer taskId, Integer siteId, BigDecimal lng, BigDecimal lat,
                                           Integer planVersion, BigDecimal locPrecision, Integer userId) {
        validateCoordinate(lng, lat);
        FieldTask t = getById(taskId);
        if (userId != null) {
            if (!isPureWorker(userId)) {
                throw new BusinessException(403, "到点核验只能由纯作业人员账号操作");
            }
            if (!userId.equals(t.getExecutorId())) {
                throw new BusinessException(403, "只有任务执行人可以进行到点核验");
            }
        }

        FieldWorkArea area = areaMapper.selectById(t.getAreaId());
        Double areaDistance = null;
        boolean inArea = false;
        if (area != null && area.getCenterLng() != null && area.getCenterLat() != null) {
            areaDistance = haversineM(lng, lat, area.getCenterLng(), area.getCenterLat());
            inArea = areaDistance <= 5000;
        }

        List<FieldSurveySite> sites = siteMapper.selectList(taskId, null, null);
        FieldSurveySite matched = null;
        Double pointDistance = null;
        boolean inPoint = sites.isEmpty();
        if (siteId != null) {
            matched = siteMapper.selectById(siteId);
            if (matched == null || !taskId.equals(matched.getTaskId())) {
                throw new BusinessException("点位不属于当前任务");
            }
            if (matched.getLng() != null && matched.getLat() != null) {
                pointDistance = haversineM(lng, lat, matched.getLng(), matched.getLat());
                inPoint = pointDistance <= (matched.getRadiusM() == null ? 30 : matched.getRadiusM());
            }
        } else {
            double nearest = Double.MAX_VALUE;
            for (FieldSurveySite site : sites) {
                if (site.getLng() == null || site.getLat() == null) continue;
                double d = haversineM(lng, lat, site.getLng(), site.getLat());
                if (d < nearest) {
                    nearest = d;
                    matched = site;
                    pointDistance = d;
                }
                double radius = site.getRadiusM() == null ? 30 : site.getRadiusM();
                if (d <= radius) inPoint = true;
            }
        }

        boolean versionMatch = planVersion == null || planVersion.equals(t.getPlanVersion());
        boolean precisionOk = locPrecision == null || locPrecision.doubleValue() <= GPS_ACCURACY_LIMIT_M;
        boolean executorMatch = userId == null || (isPureWorker(userId) && userId.equals(t.getExecutorId()));
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("inRange", inArea && inPoint);
        result.put("inArea", inArea);
        result.put("inPoint", inPoint);
        result.put("areaDistanceM", areaDistance);
        result.put("distanceM", pointDistance);
        result.put("siteId", matched == null ? null : matched.getSiteId());
        result.put("siteName", matched == null ? null : matched.getName());
        result.put("radiusM", matched == null ? null : matched.getRadiusM());
        result.put("taskVersion", t.getPlanVersion());
        result.put("versionMatch", versionMatch);
        result.put("locPrecision", locPrecision);
        result.put("precisionOk", precisionOk);
        result.put("executorMatch", executorMatch);
        return result;
    }

    @Override
    // 关键步骤：1. 校验坐标与任务存在；2. 用 checkGps 判断是否在范围内；3. 遍历点位找最近点，带出名称、距离与半径；
    // 4. 返回"是否在半径内 + 精度阈值 + 最近点信息"的明细（只读，不落库）。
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
    // 关键步骤：1. 校验登录、观察记录存在、是本人或管理员；2. 取观察所属任务（用于带出作业区）；3. 逐个附件调 sampleService.save 建样本并关联观察，
    // 成功的计数、失败的记录原因，最终返回 BatchResult 供前端提示重传。
    public BatchResult attachFiles(Integer obsId, List<Integer> fileIds, SysUser user) {
        if (user == null) throw new BusinessException(401, "未登录");
        BizObservation obs = obsMapper.selectById(obsId);
        if (obs == null) throw new BusinessException(404, "观察记录不存在");
        if (!isPureWorker(user.getUserId())) {
            throw new BusinessException(403, "只有纯作业人员账号可以补充现场附件");
        }
        if (!user.getUserId().equals(obs.getObserverId())) {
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
    // 关键步骤：纠正每页条数后分页，按"执行人 = 当前用户"查我的任务，支持状态过滤。
    public PageInfo<FieldTask> listMyTasks(Integer userId, String status, int pageNum, int pageSize) {
        if (pageSize <= 0 || pageSize > 100) pageSize = 10;
        PageHelper.startPage(pageNum, pageSize);
        List<FieldTask> list = taskMapper.selectList(null, null, userId, status);
        return new PageInfo<>(list);
    }

    @Override
    // 关键步骤：1. 校验登录、是执行人、任务处于 IN_PROGRESS/NEED_FIX；2. 核对前端提交的计划版本号，防止按旧点位采集；
    // 3. 校验坐标、定位来源、GPS 精度（超 50m 必须手工补位）、手工补位原因与各文本字段长度；4. 校验是否落在作业区与点位半径内；
    // 5. 组装并插入观察记录（PRIVATE、待审核）；6. 逐个附件转样本并关联观察，失败不阻断（由 attachFiles 补传）。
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
    // 简单委托：按任务查全部观察记录（不做权限校验，调用方已鉴权）。
    public List<BizObservation> listObservationsByTask(Integer taskId) {
        return obsMapper.selectList(null, null, taskId, null, null);
    }

    // ==================== 导出 ====================

    /** 查询导出用的任务列表（多条件过滤）。 */
    // 关键步骤：1. 先确定数据范围（普通用户强制只查自己的任务）；2. 用 selectAccessibleList 取任务；3. 再按日期区间等条件在内存里二次过滤。
    @Override
    public List<FieldTask> listForExport(Integer orgId, Integer areaId, Integer subAreaId, String execMethod,
                                         Integer executorId, String status, String startDate, String endDate,
                                         Integer speciesId, Integer userId) {
        // 1. 确定数据范围：管理员/单位负责人按权限查，普通用户只能查自己的任务
        boolean admin = isAdmin(userId);
        boolean manager = hasRole(userId, "ORG_MGR");
        if (!admin && !manager) executorId = userId;
        List<FieldTask> tasks = taskMapper.selectAccessibleList(orgId, executorId, status, userId, manager, admin);
        LocalDate start = parseDate(startDate);
        LocalDate end = parseDate(endDate);
        // 2. 在内存中按作业区、分区、执行方式、日期、物种继续过滤
        List<FieldTask> result = new ArrayList<FieldTask>();
        for (FieldTask t : tasks) {
            if (areaId != null && !areaId.equals(t.getAreaId())) continue;
            if (subAreaId != null && !subAreaId.equals(t.getSubAreaId())) continue;
            if (execMethod != null && !execMethod.isEmpty() && !execMethod.equals(t.getExecMethod())) continue;
            // 日期过滤：按任务开始日期比较
            if (start != null || end != null) {
                if (t.getStartTime() == null) continue;
                LocalDate d = t.getStartTime().toLocalDate();
                if (start != null && d.isBefore(start)) continue;
                if (end != null && d.isAfter(end)) continue;
            }
            // 物种过滤：任务下必须有该物种的观察记录
            if (speciesId != null
                    && obsMapper.selectList(null, null, t.getTaskId(), speciesId, null).isEmpty()) continue;
            result.add(t);
        }
        return result;
    }

    /** 把任务列表写成 CSV。 */
    // 关键步骤：1. 先写 UTF-8 表头；2. 逐行拼接字段（空值输出空串，文本走 safe() 转义）；3. 每行以 \n 结尾写出，IO 异常转成业务异常。
    @Override
    public void writeTaskCsv(OutputStream os, List<FieldTask> tasks) {
        try {
            // 表头：任务导出字段
            os.write("任务编号,任务名称,作业区ID,分区ID,执行方式,执行人,优先级,状态,计划版本,开始时间,结束时间,坐标系,来源\n"
                    .getBytes(StandardCharsets.UTF_8));
            // 逐行拼接任务字段；safe() 负责处理逗号、引号和公式注入
            for (FieldTask t : tasks) {
                StringBuilder sb = new StringBuilder();
                sb.append(safe(t.getTaskNo())).append(',');
                sb.append(safe(t.getName())).append(',');
                sb.append(t.getAreaId() != null ? t.getAreaId() : "").append(',');
                sb.append(t.getSubAreaId() != null ? t.getSubAreaId() : "").append(',');
                sb.append(safe(t.getExecMethod())).append(',');
                sb.append(t.getExecutorId() != null ? t.getExecutorId() : "").append(',');
                sb.append(t.getPriority() != null ? t.getPriority() : "").append(',');
                sb.append(safe(t.getStatus())).append(',');
                sb.append(t.getPlanVersion() != null ? t.getPlanVersion() : "").append(',');
                sb.append(t.getStartTime() != null ? t.getStartTime().toString() : "").append(',');
                sb.append(t.getEndTime() != null ? t.getEndTime().toString() : "").append(',');
                sb.append("WGS84").append(',');
                sb.append("TASK_MANAGEMENT");
                sb.append('\n');
                os.write(sb.toString().getBytes(StandardCharsets.UTF_8));
            }
        } catch (java.io.IOException e) {
            throw new BusinessException("写出 CSV 失败: " + e.getMessage());
        }
    }

    /** 查询导出用的观察记录（多条件过滤）。 */
    // 关键步骤：1. 先按"指定任务 / 管理员 / 指定单位管理者 / 单位管理者遍历所属单位 / 普通用户本人"确定基础数据集；
    // 2. 再在内存里按执行方式、作业区、分区、观察人、观察日期做二次过滤后返回。
    @Override
    public List<BizObservation> listObservationsForExport(Integer taskId, Integer orgId, Integer areaId,
                                                          Integer subAreaId, String execMethod, Integer executorId,
                                                          Integer speciesId, String startDate, String endDate,
                                                          Integer userId) {
        // 1. 先确定数据范围：指定任务 / 管理员 / 单位负责人 / 普通用户
        List<BizObservation> base;
        if (taskId != null) {
            checkTaskAccess(taskId, userId, true);
            base = obsMapper.selectList(null, orgId, taskId, speciesId, null);
        } else if (isAdmin(userId)) {
            base = obsMapper.selectList(null, orgId, null, speciesId, null);
        } else if (orgId != null) {
            assertOrgManager(orgId, userId);
            base = obsMapper.selectList(null, orgId, null, speciesId, null);
        } else {
            base = new ArrayList<BizObservation>();
            if (hasRole(userId, "ORG_MGR")) {
                for (OrgMember membership : memberMapper.selectList(null, userId, 1)) {
                    base.addAll(obsMapper.selectList(null, membership.getOrgId(), null, speciesId, null));
                }
            } else {
                base = obsMapper.selectList(userId, null, null, speciesId, null);
            }
        }
        LocalDate start = parseDate(startDate);
        LocalDate end = parseDate(endDate);
        // 2. 再按作业区、分区、观察人、日期做二次过滤
        List<BizObservation> result = new ArrayList<BizObservation>();
        for (BizObservation o : base) {
            if (execMethod != null && !execMethod.isEmpty()) {
                FieldTask task = taskMapper.selectById(o.getTaskId());
                if (task == null || !execMethod.equals(task.getExecMethod())) continue;
            }
            if (areaId != null && !areaId.equals(o.getAreaId())) continue;
            if (subAreaId != null && !subAreaId.equals(o.getSubAreaId())) continue;
            if (executorId != null && !executorId.equals(o.getObserverId())) continue;
            if (start != null || end != null) {
                if (o.getObsDate() == null) continue;
                if (start != null && o.getObsDate().isBefore(start)) continue;
                if (end != null && o.getObsDate().isAfter(end)) continue;
            }
            result.add(o);
        }
        return result;
    }

    @Override
    // 数据范围校验：管理员放行；manage=true 要求本单位管理者；否则任务执行人本人、或本单位管理者也可访问，其余抛 403。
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
    // 关键步骤：1. 校验管理权限；2. 只允许删除 DRAFT/CANCELLED 任务；3. 已有观察成果的任务禁止删除（只能归档）；
    // 4. 走 logicDelete 置删除标记，保留历史数据。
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

    // 断言"执行人"身份：必须是纯 WORKER 账号且是该任务的 executorId，否则抛 403。
    private void requireExecutor(FieldTask task, Integer userId) {
        if (!isPureWorker(userId)) {
            throw new BusinessException(403, "只有纯作业人员（WORKER）账号可以执行任务");
        }
        if (!userId.equals(task.getExecutorId())) {
            throw new BusinessException(403, "只有任务执行人可以执行此操作");
        }
    }

    /** 纯作业人员：拥有 WORKER 角色，且没有发布/管理类角色。 */
    private boolean isPureWorker(Integer userId) {
        if (userId == null) return false;
        List<String> roles = userRoleService.getRoleCodesByUserId(userId);
        if (roles == null || !roles.contains("WORKER")) return false;
        return !roles.contains("ORG_MGR") && !roles.contains("ADMIN") && !roles.contains("SUPER_ADMIN");
    }

    private void requireWorkerExecutor(Integer orgId, Integer userId) {
        if (!isPureWorker(userId)) {
            throw new BusinessException(400, "执行人必须为纯作业人员（WORKER）角色账号");
        }
        if (!isMember(orgId, userId)) {
            throw new BusinessException(403, "执行人必须是本单位的有效成员");
        }
    }

    // 断言"本单位管理者"：管理员放行，否则要求 ORG_MGR 角色且是该单位在册成员。
    private void assertOrgManager(Integer orgId, Integer userId) {
        if (isAdmin(userId)) return;
        if (!hasRole(userId, "ORG_MGR") || !isMember(orgId, userId)) {
            throw new BusinessException(403, "仅本单位管理者可执行此操作");
        }
    }

    // 断言"本单位有效成员"：分派/接单时用，管理员不受限。
    private void requireMember(Integer orgId, Integer userId) {
        if (!isAdmin(userId) && !isMember(orgId, userId)) {
            throw new BusinessException(403, "执行人必须是本单位的有效成员");
        }
    }

    // 判断用户是否为该单位的在册成员（status=1）。
    private boolean isMember(Integer orgId, Integer userId) {
        return orgId != null && userId != null
                && !memberMapper.selectList(orgId, userId, 1).isEmpty();
    }

    // 判断是否平台管理员（ADMIN 或 SUPER_ADMIN）。
    private boolean isAdmin(Integer userId) {
        return hasRole(userId, "ADMIN") || hasRole(userId, "SUPER_ADMIN");
    }

    // 通用角色判断：取用户角色编码列表做 contains，列表为空返回 false。
    private boolean hasRole(Integer userId, String role) {
        List<String> roles = userRoleService.getRoleCodesByUserId(userId);
        return roles != null && roles.contains(role);
    }

    /** 校验分区存在、启用、边界有效，并且属于当前作业区。 */
    // subAreaId 为空表示"不分区"，直接返回；否则要求分区存在、属于该作业区、status=1 且边界非空。
    private void validateSubArea(Integer areaId, Integer subAreaId) {
        if (subAreaId == null) return;
        FieldSubArea sub = subAreaMapper.selectById(subAreaId);
        if (sub == null || !areaId.equals(sub.getAreaId())
                || sub.getStatus() == null || sub.getStatus() != 1) {
            throw new BusinessException("分区不存在、已停用或不属于该作业区");
        }
        if (sub.getBoundaryJson() == null || sub.getBoundaryJson().trim().isEmpty()) {
            throw new BusinessException("所选分区尚未保存有效边界");
        }
    }

    // 经纬度范围校验：任一为空，或经度超 ±180、纬度超 ±90 都抛异常。
    private void validateCoordinate(BigDecimal lng, BigDecimal lat) {
        if (lng == null || lat == null
                || lng.abs().compareTo(BigDecimal.valueOf(180)) > 0
                || lat.abs().compareTo(BigDecimal.valueOf(90)) > 0) {
            throw new BusinessException("经纬度超出有效范围");
        }
    }

    /** 把观察记录写成 CSV。 */
    // 关键步骤：先写表头，再逐行拼接观察字段（文本统一走 safe() 转义），IO 异常转成业务异常。
    @Override
    public void writeObservationCsv(OutputStream os, List<BizObservation> obsList) {
        try {
            // 表头：观察记录导出字段
            os.write("观察ID,观察人,任务ID,物种ID,暂定名,日期,经度,纬度,坐标系,定位来源,定位精度,数量,生境,行为,说明\n"
                    .getBytes(StandardCharsets.UTF_8));
            // 逐行拼接观察记录；safe() 负责处理逗号、引号和公式注入
            for (BizObservation o : obsList) {
                StringBuilder sb = new StringBuilder();
                sb.append(o.getObsId() != null ? o.getObsId() : "").append(',');
                sb.append(o.getObserverId() != null ? o.getObserverId() : "").append(',');
                sb.append(o.getTaskId() != null ? o.getTaskId() : "").append(',');
                sb.append(o.getSpeciesId() != null ? o.getSpeciesId() : "").append(',');
                sb.append(safe(o.getTentativeName())).append(',');
                sb.append(o.getObsDate() != null ? o.getObsDate().toString() : "").append(',');
                sb.append(o.getLng() != null ? o.getLng() : "").append(',');
                sb.append(o.getLat() != null ? o.getLat() : "").append(',');
                sb.append("WGS84").append(',');
                sb.append(safe(o.getLocSource())).append(',');
                sb.append(o.getLocPrecision() != null ? o.getLocPrecision() : "").append(',');
                sb.append(o.getQuantity() != null ? o.getQuantity() : "").append(',');
                sb.append(safe(o.getHabitat())).append(',');
                sb.append(safe(o.getBehavior())).append(',');
                sb.append(safe(o.getDescription()));
                sb.append('\n');
                os.write(sb.toString().getBytes(StandardCharsets.UTF_8));
            }
        } catch (java.io.IOException e) {
            throw new BusinessException("写出 CSV 失败: " + e.getMessage());
        }
    }

    // CSV 字段安全处理：null 输出空串；以 = + @ - 开头的文本前置单引号防公式注入；整体用双引号包裹并转义内部引号。
    private String safe(String s) {
        if (s == null) return "";
        // 避免电子表格把用户文本当作公式执行。
        if (s.matches("^[=+@\\-].*")) s = "'" + s;
        // CSV 安全：引号包裹 + 转义内部引号
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }
}
