package com.senzhi.controller;

import com.github.pagehelper.PageInfo;
import com.senzhi.common.annotation.RequireRole;
import com.senzhi.common.result.Result;
import com.senzhi.common.result.BatchResult;
import com.senzhi.common.result.BusinessException;
import com.senzhi.common.web.BaseController;
import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.BizObservation;
import com.senzhi.entity.FieldDroneFlight;
import com.senzhi.entity.FieldSurveySite;
import com.senzhi.entity.FieldTask;
import com.senzhi.entity.FieldTaskAcceptance;
import com.senzhi.entity.FieldTaskAssignment;
import com.senzhi.entity.FieldTaskException;
import com.senzhi.entity.FieldTaskPlanSnapshot;
import com.senzhi.entity.OrgMember;
import com.senzhi.entity.SysUser;
import com.senzhi.service.TaskService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 野外调查任务控制器 —— 覆盖任务的全生命周期：建计划、发布、接单、执行、提交、验收、取消，以及样点、分派、异常审批、无人机架次和 CSV 导出。
 * <p>调用链：任务列表/详情页、管理者后台、手机端（8 号）采集页、统计大屏（9 号）→ 本类 → TaskService → FieldTaskMapper 等
 * → field_task、field_task_plan_snapshot、field_survey_site、field_task_assignment、field_task_exception、field_task_acceptance、
 * field_drone_flight、biz_observation 等表。</p>
 * <p>权限：所有接口都要求已登录；查询类接口在方法内用 checkTaskAccess 按“本人任务 / 本单位任务 / 管理员”收敛数据；
 * 计划类写操作（创建、修改、发布、重开、取消、验收、分派、异常审批、样点增删改、统计与导出）需 ORG_MGR/ADMIN/SUPER_ADMIN；
 * 执行类操作（接单、开始、提交、提交异常、登记/修改/删除架次、提交观察、到点核验）仅限纯 WORKER 作业人员账号。游客无法访问。</p>
 * <p>作者：森知团队</p>
 */
/** 野外调查任务 Controller —— 任务全流程 + 样点 + 验收 + 导出 */
@RestController
@RequestMapping("/api/task")
public class TaskController extends BaseController {

    @Autowired private TaskService taskService;

    // ============== 任务基础 CRUD ==============

    /**
     * POST /api/task 创建任务，初始状态为 DRAFT（草稿）。
     * @param task 请求体里的任务信息（名称、所属项目/单位、作业区、执行方式、起止时间等）
     * @param req 当前请求，用于从 Session 取登录用户作为创建人
     * @return Result.data 为保存后的 FieldTask（含生成的 taskId）
     */
    /** 创建任务（状态 DRAFT） */
    @PostMapping
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<FieldTask> create(@RequestBody FieldTask task,
                                     HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        FieldTask t = taskService.create(task, user.getUserId());
        return Result.ok("任务已创建", t);
    }

    /**
     * GET /api/task/list 分页查询任务列表，数据范围按当前用户角色过滤。
     * @param orgId 单位 ID，可选
     * @param executorId 执行人 ID，可选
     * @param status 任务状态，可选（DRAFT/TO_ACCEPT/TO_START/IN_PROGRESS/TO_ACCEPTANCE/NEED_FIX/COMPLETED/CANCELLED）
     * @param pageNum 页码，从 1 开始，默认 1
     * @param pageSize 每页条数，默认 10
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为 PageInfo，list 是 FieldTask 列表（任务名、单位、执行人、状态、时间范围、版本等）
     */
    /** 任务列表（分页 + 过滤） */
    @GetMapping("/list")
    public Result<PageInfo<FieldTask>> list(
            @RequestParam(required = false) Integer orgId,
            @RequestParam(required = false) Integer executorId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        PageInfo<FieldTask> info = taskService.listForUser(
            orgId, executorId, status, pageNum, pageSize, user.getUserId());
        return Result.ok(info);
    }

    /**
     * GET /api/task/{taskId} 查看任务详情。
     * @param taskId 任务 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户（先做 checkTaskAccess 权限校验）
     * @return Result.data 为 FieldTask（任务全部基本信息与本流程状态）
     * @throws BusinessException 403 无权访问该任务；404 任务不存在
     */
    /** 任务详情 */
    @GetMapping("/{taskId}")
    public Result<FieldTask> detail(@PathVariable Integer taskId,
                                     HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.checkTaskAccess(taskId, user.getUserId(), false);
        return Result.ok(taskService.getById(taskId));
    }

    /**
     * PUT /api/task/{taskId} 修改任务（仅 DRAFT 草稿状态可改）。
     * @param taskId 任务 ID（路径参数），会回填到请求体对象上
     * @param task 请求体里的待更新字段
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为空，仅表示更新成功
     */
    /** 更新任务（仅 DRAFT 状态可修改） */
    @PutMapping("/{taskId}")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<?> update(@PathVariable Integer taskId,
                             @RequestBody FieldTask task,
                             HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        task.setTaskId(taskId);
        taskService.update(task, user.getUserId());
        return Result.ok();
    }

    // ============== 任务状态流转 ==============

    /**
     * POST /api/task/{taskId}/publish 发布任务（草稿/待接收 → 待接收），同时生成计划快照。
     * @param taskId 任务 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为提示文案“任务已发布”
     */
    /** 发布（DRAFT/TO_ACCEPT → TO_ACCEPT） */
    @PostMapping("/{taskId}/publish")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<?> publish(@PathVariable Integer taskId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.publish(taskId, user.getUserId());
        return Result.ok("任务已发布");
    }

    /**
     * POST /api/task/{taskId}/reopen 把已发布的任务退回草稿，便于修改点位后重新发布（会升版本）。
     * @param taskId 任务 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为提示文案“计划已重开，可修改点位后重新发布”
     */
    /** 重开计划（TO_ACCEPT → DRAFT），修改后可重新发布并升版 */
    @PostMapping("/{taskId}/reopen")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<?> reopenPlan(@PathVariable Integer taskId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.reopenPlan(taskId, user.getUserId());
        return Result.ok("计划已重开，可修改点位后重新发布");
    }

    /**
     * POST /api/task/{taskId}/accept 执行人接单或由管理者指派执行人（待接收 → 待开始）。
     * @param taskId 任务 ID（路径参数）
     * @param executorId 执行人用户 ID，可选；不传则把当前登录用户设为执行人
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为提示文案“已分配执行人”
     */
    /** 执行人本人接单（TO_ACCEPT → TO_START） */
    @PostMapping("/{taskId}/accept")
    @RequireRole({"WORKER"})
    public Result<?> accept(@PathVariable Integer taskId,
                             @RequestParam(required = false) Integer executorId,
                             HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        Integer target = executorId != null ? executorId : user.getUserId();
        taskService.accept(taskId, target, user.getUserId());
        return Result.ok("已分配执行人");
    }

    /**
     * POST /api/task/{taskId}/start 开始执行任务（待开始 → 进行中）。
     * @param taskId 任务 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为提示文案“任务已开始”
     */
    /** 开始执行（TO_START → IN_PROGRESS） */
    @PostMapping("/{taskId}/start")
    @RequireRole({"WORKER"})
    public Result<?> start(@PathVariable Integer taskId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.start(taskId, user.getUserId());
        return Result.ok("任务已开始");
    }

    /**
     * POST /api/task/{taskId}/submit 提交任务成果，进入验收环节（进行中/待补正 → 待验收）。
     * @param taskId 任务 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为提示文案“成果已提交，等待验收”
     */
    /** 提交成果（IN_PROGRESS / NEED_FIX → TO_ACCEPTANCE） */
    @PostMapping("/{taskId}/submit")
    @RequireRole({"WORKER"})
    public Result<?> submit(@PathVariable Integer taskId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.submit(taskId, user.getUserId());
        return Result.ok("成果已提交，等待验收");
    }

    /**
     * POST /api/task/{taskId}/cancel 取消任务。
     * @param taskId 任务 ID（路径参数）
     * @param reason 取消原因，可选
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为提示文案“任务已取消”
     */
    /** 取消任务 */
    @PostMapping("/{taskId}/cancel")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<?> cancel(@PathVariable Integer taskId,
                             @RequestParam(required = false) String reason,
                             HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.cancel(taskId, reason, user.getUserId());
        return Result.ok("任务已取消");
    }

    /**
     * POST /api/task/{taskId}/accept-result 验收通过，任务完成（待验收 → 已完成），并记录验收历史。
     * @param taskId 任务 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为提示文案“验收通过”
     */
    /** 验收通过（TO_ACCEPTANCE → COMPLETED） */
    @PostMapping("/{taskId}/accept-result")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<?> acceptResult(@PathVariable Integer taskId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.acceptResult(taskId, user.getUserId());
        return Result.ok("验收通过");
    }

    /**
     * POST /api/task/{taskId}/reject-result 验收驳回，任务退回待补正（待验收 → 待补正）。
     * @param taskId 任务 ID（路径参数）
     * @param reason 驳回原因，可选（会写入验收记录并通知执行人）
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为提示文案“已驳回成果”
     */
    /** 验收驳回（TO_ACCEPTANCE → NEED_FIX） */
    @PostMapping("/{taskId}/reject-result")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<?> rejectResult(@PathVariable Integer taskId,
                                   @RequestParam(required = false) String reason,
                                   HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.rejectResult(taskId, reason, user.getUserId());
        return Result.ok("已驳回成果");
    }

    // ============== 分派 ==============

    /**
     * POST /api/task/{taskId}/assign 分派任务：指定负责人与执行人，并写入一条分派历史。
     * @param taskId 任务 ID（路径参数）
     * @param leaderId 负责人用户 ID，可选
     * @param executorId 执行人用户 ID，必填
     * @param note 分派备注，可选
     * @param req 当前请求，用于从 Session 取登录用户作为分派人
     * @return Result.data 为提示文案“任务已分派”
     */
    /** 分派任务：指定负责人/执行人，写入分派历史 */
    // 触发：任务详情页点击【分派任务】按钮时调用
    @PostMapping("/{taskId}/assign")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<?> assign(@PathVariable Integer taskId,
                             @RequestParam(required = false) Integer leaderId,
                             @RequestParam Integer executorId,
                             @RequestParam(required = false) String note,
                             HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.assign(taskId, leaderId, executorId, note, user.getUserId());
        return Result.ok("任务已分派");
    }

    /**
     * GET /api/task/{taskId}/executors 查询任务所属单位内可选执行人（纯 WORKER 账号）。
     * @param taskId 任务 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户（先做权限校验）
     * @return Result.data 为 List&lt;OrgMember&gt; 可选执行人列表
     */
    @GetMapping("/{taskId}/executors")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<List<OrgMember>> executors(@PathVariable Integer taskId,
                                              HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return Result.ok(taskService.listEligibleExecutors(taskId, user.getUserId()));
    }

    /**
     * GET /api/task/{taskId}/assignments 查看任务的分派历史（谁在什么时候把任务派给了谁）。
     * @param taskId 任务 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户（先做权限校验）
     * @return Result.data 为 List&lt;FieldTaskAssignment&gt; 分派记录列表
     */
    /** 分派历史 */
    // 触发：打开任务详情页时自动加载分派历史
    @GetMapping("/{taskId}/assignments")
    public Result<List<FieldTaskAssignment>> assignments(@PathVariable Integer taskId,
                                                          HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.checkTaskAccess(taskId, user.getUserId(), false);
        return Result.ok(taskService.listAssignments(taskId));
    }

    // ============== 异常审批 ==============

    /**
     * POST /api/task/{taskId}/exception 作业人员提交异常申请（如手工补位、漏点说明）。
     * @param taskId 任务 ID（路径参数）
     * @param siteId 关联样点 ID，可选
     * @param exceptionType 异常类型，默认 LOCATION_REPAIR（位置修正），其他类型如 MISSED_POINT
     * @param reason 申请原因，必填
     * @param originalLng 原始经度，可选
     * @param originalLat 原始纬度，可选
     * @param correctedLng 修正后经度，可选
     * @param correctedLat 修正后纬度，可选
     * @param req 当前请求，用于从 Session 取登录用户作为申请人
     * @return Result.data 为新建的 FieldTaskException
     */
    /** 作业人员提交手工补位/漏点申请 */
    // 触发：任务进行中/需补正时，作业人员在详情页点击【提交异常申请】
    @PostMapping("/{taskId}/exception")
    @RequireRole({"WORKER"})
    public Result<FieldTaskException> submitException(@PathVariable Integer taskId,
                                                       @RequestParam(required = false) Integer siteId,
                                                       @RequestParam(defaultValue = "LOCATION_REPAIR") String exceptionType,
                                                       @RequestParam String reason,
                                                       @RequestParam(required = false) BigDecimal originalLng,
                                                       @RequestParam(required = false) BigDecimal originalLat,
                                                       @RequestParam(required = false) BigDecimal correctedLng,
                                                       @RequestParam(required = false) BigDecimal correctedLat,
                                                       HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return Result.ok("异常申请已提交", taskService.submitException(
                taskId, siteId, user.getUserId(), exceptionType, reason,
                originalLng, originalLat, correctedLng, correctedLat));
    }

    /**
     * GET /api/task/{taskId}/exceptions 查看任务的异常申请列表。
     * @param taskId 任务 ID（路径参数）
     * @param status 审批状态，可选（如 PENDING/APPROVED/REJECTED）
     * @param req 当前请求，用于从 Session 取登录用户（先做权限校验）
     * @return Result.data 为 List&lt;FieldTaskException&gt; 异常申请列表
     */
    /** 任务异常申请列表 */
    // 触发：打开任务详情页时自动加载异常列表
    @GetMapping("/{taskId}/exceptions")
    public Result<List<FieldTaskException>> exceptions(@PathVariable Integer taskId,
                                                        @RequestParam(required = false) String status,
                                                        HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.checkTaskAccess(taskId, user.getUserId(), false);
        return Result.ok(taskService.listExceptions(taskId, status));
    }

    /**
     * POST /api/task/{taskId}/exception/{exceptionId}/approve 管理者审批异常申请（批准或驳回）。
     * @param taskId 任务 ID（路径参数，仅用于路由定位，业务以 exceptionId 为准）
     * @param exceptionId 异常申请 ID（路径参数）
     * @param approved 是否批准，必填，true 批准 / false 驳回
     * @param reason 审批意见/驳回原因，可选
     * @param req 当前请求，用于从 Session 取登录用户作为审批人
     * @return Result.data 为提示文案“已批准”或“已驳回”
     */
    /** 管理者审批异常申请 */
    // 触发：管理者在详情页异常列表中点击【批准】或【驳回】
    @PostMapping("/{taskId}/exception/{exceptionId}/approve")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<?> approveException(@PathVariable Integer taskId,
                                       @PathVariable Integer exceptionId,
                                       @RequestParam boolean approved,
                                       @RequestParam(required = false) String reason,
                                       HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.approveException(exceptionId, approved, reason, user.getUserId());
        return Result.ok(approved ? "已批准" : "已驳回");
    }

    // ============== 验收检查 / 统计 / 8号执行要求 ==============

    /**
     * GET /api/task/{taskId}/acceptance-check 验收前自检：必到点是否到齐、照片数量是否达标、例外是否已批准。
     * @param taskId 任务 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为 Map，含检查项与是否通过的明细（具体键见 TaskService.acceptanceCheck）
     */
    /** 验收前检查：必到点、照片数量、已批准例外 */
    // 触发：任务待验收时，管理者在详情页点击【验收检查】
    @GetMapping("/{taskId}/acceptance-check")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<Map<String, Object>> acceptanceCheck(@PathVariable Integer taskId,
                                                        HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return Result.ok(taskService.acceptanceCheck(taskId, user.getUserId()));
    }

    /**
     * GET /api/task/{taskId}/requirements 手机端（8 号）拉取任务执行要求：任务本体 + 最新计划快照 + 计划点位。
     * @param taskId 任务 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户（先做权限校验）
     * @return Result.data 为 Map：task（FieldTask）、snapshot（最新 FieldTaskPlanSnapshot，可能为 null）、
     *         points（该快照下的计划点位列表）
     */
    /** 8 号执行要求：任务 + 最新快照 + 计划点 */
    // 触发：8 号手机端请求任务执行要求时调用（非本页面按钮）
    @GetMapping("/{taskId}/requirements")
    public Result<Map<String, Object>> requirements(@PathVariable Integer taskId,
                                                     HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.checkTaskAccess(taskId, user.getUserId(), false);
        FieldTask task = taskService.getById(taskId);
        FieldTaskPlanSnapshot snapshot = taskService.getLatestPlan(taskId);
        Map<String, Object> m = new HashMap<String, Object>();
        m.put("task", task);
        m.put("snapshot", snapshot);
        m.put("points", taskService.listPlanPoints(
                snapshot == null ? null : snapshot.getSnapshotId()));
        return Result.ok(m);
    }

    /**
     * GET /api/task/{taskId}/acceptances 查看任务的验收历史（通过/驳回记录）。
     * @param taskId 任务 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户（服务层做权限校验）
     * @return Result.data 为 List&lt;FieldTaskAcceptance&gt; 验收记录列表（结论、验收人、时间、意见等）
     */
    /** 验收历史：PASS / REJECT 记录 */
    // 触发：打开任务详情页时自动加载验收历史
    @GetMapping("/{taskId}/acceptances")
    public Result<List<FieldTaskAcceptance>> acceptances(@PathVariable Integer taskId,
                                                          HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return Result.ok(taskService.listAcceptances(taskId, user.getUserId()));
    }

    /**
     * POST /api/task/{taskId}/flight 登记一次无人机架次（起降时间、航线、覆盖点位等）。
     * @param taskId 任务 ID（路径参数）
     * @param flight 请求体里的架次信息
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为新建的 FieldDroneFlight
     */
    /** 无人机架次：登记 */
    // 触发：无人机任务详情页点击【保存架次】
    @PostMapping("/{taskId}/flight")
    @RequireRole({"WORKER"})
    public Result<FieldDroneFlight> addFlight(@PathVariable Integer taskId,
                                               @RequestBody FieldDroneFlight flight,
                                               HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return Result.ok("架次已登记", taskService.addDroneFlight(taskId, flight, user.getUserId()));
    }

    /**
     * PUT /api/task/{taskId}/flight/{flightId} 修改已登记的无人机架次。
     * @param taskId 任务 ID（路径参数，用于路由定位）
     * @param flightId 架次 ID（路径参数）
     * @param flight 请求体里的待更新字段
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为更新后的 FieldDroneFlight
     */
    /** 无人机架次：修改 */
    // 触发：无人机任务详情页点击架次【编辑】时调用
    @PutMapping("/{taskId}/flight/{flightId}")
    @RequireRole({"WORKER"})
    public Result<FieldDroneFlight> updateFlight(@PathVariable Integer taskId,
                                                  @PathVariable Integer flightId,
                                                  @RequestBody FieldDroneFlight flight,
                                                  HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return Result.ok("架次已更新", taskService.updateDroneFlight(flightId, flight, user.getUserId()));
    }

    /**
     * DELETE /api/task/{taskId}/flight/{flightId} 删除一条无人机架次记录。
     * @param taskId 任务 ID（路径参数，用于路由定位）
     * @param flightId 架次 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为提示文案“架次已删除”
     */
    /** 无人机架次：删除 */
    // 触发：无人机任务详情页点击架次【删除】时调用
    @DeleteMapping("/{taskId}/flight/{flightId}")
    @RequireRole({"WORKER"})
    public Result<?> deleteFlight(@PathVariable Integer taskId,
                                  @PathVariable Integer flightId,
                                  HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.deleteDroneFlight(flightId, user.getUserId());
        return Result.ok("架次已删除");
    }

    /**
     * GET /api/task/{taskId}/flights 查看任务的无人机架次列表。
     * @param taskId 任务 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户（服务层做权限校验）
     * @return Result.data 为 List&lt;FieldDroneFlight&gt; 架次列表
     */
    /** 无人机架次：列表 */
    // 触发：打开无人机任务详情页时自动加载架次列表
    @GetMapping("/{taskId}/flights")
    public Result<List<FieldDroneFlight>> flights(@PathVariable Integer taskId,
                                                   HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return Result.ok(taskService.listDroneFlights(taskId, user.getUserId()));
    }

    /**
     * GET /api/task/{taskId}/collection-status 手机端（8 号）查询采集进度：逐点是否到点、照片数、已批准例外。
     * @param taskId 任务 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户（服务层做权限校验）
     * @return Result.data 为 Map，含各点位采集状态与整体完成度（具体键见 TaskService.collectionStatus）
     */
    /** 8 号采集状态：逐点返回是否到点、照片数、已批准例外 */
    // 触发：8 号手机端请求采集状态时调用（非本页面按钮）
    @GetMapping("/{taskId}/collection-status")
    public Result<Map<String, Object>> collectionStatus(@PathVariable Integer taskId,
                                                         HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return Result.ok(taskService.collectionStatus(taskId, user.getUserId()));
    }

    /**
     * GET /api/task/stats 统计大屏（9 号）用的任务进度统计，可按作业区和日期范围筛选。
     * @param areaId 作业区 ID，可选
     * @param startDate 开始日期，可选，格式 yyyy-MM-dd
     * @param endDate 结束日期，可选
     * @param req 当前请求，仅用于校验是否已登录
     * @return Result.data 为 Map，含各维度的任务数量/进度统计（具体键见 TaskService.taskStats）
     */
    /** 9 号概览：按作业区、日期筛选的任务进度统计 */
    // 触发：9 号统计大屏请求任务进度时调用；任务列表页加载进度统计条时也会调用
    @GetMapping("/stats")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<Map<String, Object>> stats(@RequestParam(required = false) Integer areaId,
                                              @RequestParam(required = false) String startDate,
                                              @RequestParam(required = false) String endDate,
                                              HttpServletRequest req) {
        SessionUtil.requireUser(req);
        return Result.ok(taskService.taskStats(areaId, startDate, endDate));
    }

    // ============== 我的任务 / 观察记录 ==============

    /**
     * GET /api/task/my 我作为执行人的任务列表。
     * @param status 任务状态，可选
     * @param pageNum 页码，从 1 开始，默认 1
     * @param pageSize 每页条数，默认 10
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为 PageInfo，list 是分给我的 FieldTask 列表
     */
    /** 我的任务（当前用户作为执行人，可选 status 过滤） */
    @GetMapping("/my")
    public Result<PageInfo<FieldTask>> myTasks(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return Result.ok(taskService.listMyTasks(user.getUserId(), status, pageNum, pageSize));
    }

    /**
     * POST /api/task/{taskId}/observe 现场提交一条观察记录（含定位、生境、行为、数量和附件）。
     * <p>入参会组装成 BizObservation 交给 TaskService，服务内部会做“到点核验、手工补位校验”等业务规则。</p>
     * @param taskId 任务 ID（路径参数）
     * @param lng 经度，必填
     * @param lat 纬度，必填
     * @param speciesId 物种 ID，可选（未鉴定时不传）
     * @param tentativeName 暂定名/俗称，可选（未鉴定时填写）
     * @param description 备注描述，可选
     * @param siteId 关联样点 ID，可选
     * @param locSource 定位来源，默认 MANUAL（手工录入），也可 GPS/MAP
     * @param locPrecision 定位精度（米），可选
     * @param quantity 数量，可选
     * @param habitat 生境，可选
     * @param behavior 行为，可选
     * @param obsDate 观察日期，可选，格式 yyyy-MM-dd
     * @param rawLng 原始经度（手工补位前），可选
     * @param rawLat 原始纬度（手工补位前），可选
     * @param manualReason 手工补位原因，可选
     * @param taskVersion 提交时依据的任务计划版本，可选
     * @param fileIds 附件文件 ID 串，可选，多个用逗号/分号分隔
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为新建的 BizObservation
     * @throws BusinessException 400 观察日期格式不对或附件编号不合法；其他业务规则违规由 Service 抛出
     */
    /** 提交观察记录（现场采集：日期、数量、生境、行为、定位与手工补位） */
    @PostMapping("/{taskId}/observe")
    @RequireRole({"WORKER"})
    public Result<BizObservation> observe(@PathVariable Integer taskId,
                                           @RequestParam BigDecimal lng,
                                           @RequestParam BigDecimal lat,
                                           @RequestParam(required = false) Integer speciesId,
                                           @RequestParam(required = false) String tentativeName,
                                           @RequestParam(required = false) String description,
                                           @RequestParam(required = false) Integer siteId,
                                           @RequestParam(defaultValue = "MANUAL") String locSource,
                                           @RequestParam(required = false) BigDecimal locPrecision,
                                           @RequestParam(required = false) Integer quantity,
                                           @RequestParam(required = false) String habitat,
                                           @RequestParam(required = false) String behavior,
                                           @RequestParam(required = false) String obsDate,
                                           @RequestParam(required = false) BigDecimal rawLng,
                                           @RequestParam(required = false) BigDecimal rawLat,
                                           @RequestParam(required = false) String manualReason,
                                           @RequestParam(required = false) Integer taskVersion,
                                           @RequestParam(required = false) String fileIds,
                                           HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        BizObservation input = new BizObservation();
        input.setLng(lng);
        input.setLat(lat);
        input.setSpeciesId(speciesId);
        input.setTentativeName(tentativeName);
        input.setDescription(description);
        input.setSiteId(siteId);
        input.setLocSource(locSource);
        input.setLocPrecision(locPrecision);
        input.setQuantity(quantity);
        input.setHabitat(habitat);
        input.setBehavior(behavior);
        input.setObsDate(parseDate(obsDate));
        input.setRawLng(rawLng);
        input.setRawLat(rawLat);
        input.setManualReason(manualReason);
        input.setTaskVersion(taskVersion);
        BizObservation obs = taskService.submitObservation(taskId, user, input, splitIds(fileIds));
        return Result.ok("观察记录已提交", obs);
    }

    /** 私有辅助：把 yyyy-MM-dd 字符串解析成 LocalDate，空值返回 null，格式错抛 400。 */
    private java.time.LocalDate parseDate(String text) {
        if (text == null || text.trim().isEmpty()) return null;
        try {
            return java.time.LocalDate.parse(text.trim());
        } catch (java.time.format.DateTimeParseException e) {
            throw new BusinessException(400, "观察日期格式应为 yyyy-MM-dd");
        }
    }

    /** 私有辅助：把逗号/分号分隔的附件编号串解析成整数列表，空串返回 null，非法编号抛 400。 */
    /** 逗号/分号分隔的附件编号 */
    private List<Integer> splitIds(String text) {
        if (text == null || text.trim().isEmpty()) return null;
        List<Integer> ids = new ArrayList<Integer>();
        for (String part : text.split("[,;]+")) {
            String t = part.trim();
            if (t.isEmpty()) continue;
            try {
                ids.add(Integer.valueOf(t));
            } catch (NumberFormatException e) {
                throw new BusinessException(400, "附件编号不合法：" + t);
            }
        }
        return ids;
    }

    /**
     * DELETE /api/task/{taskId} 删除（逻辑删除）一个任务，只有草稿/已取消等可删状态才允许。
     * @param taskId 任务 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为提示文案“任务已删除”；不允许删除时由 Service 抛业务异常
     */
    @DeleteMapping("/{taskId}")
    public Result<?> delete(@PathVariable Integer taskId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.deleteTask(taskId, user.getUserId());
        return Result.ok("任务已删除");
    }

    /**
     * POST /api/task/batch-delete 批量删除任务（逐条校验，失败原因逐条返回）。
     * @param ids 任务 ID 列表（表单参数 ids）
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为 BatchResult（成功条数 + 每条失败原因）
     */
    @PostMapping("/batch-delete")
    public Result<BatchResult> batchDelete(@RequestParam("ids") List<Integer> ids,
                                            HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        BatchResult result = new BatchResult();
        for (Integer id : ids) {
            try {
                taskService.deleteTask(id, user.getUserId());
                result.success();
            } catch (BusinessException e) {
                result.fail(id, e.getMessage());
            }
        }
        return Result.ok(result);
    }

    /**
     * GET /api/task/{taskId}/observations 查看某个任务下的全部观察记录。
     * @param taskId 任务 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户（先做权限校验）
     * @return Result.data 为 List&lt;BizObservation&gt; 该任务的观察记录列表
     */
    /** 任务的观察记录列表 */
    @GetMapping("/{taskId}/observations")
    public Result<List<BizObservation>> observations(@PathVariable Integer taskId,
                                                     HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.checkTaskAccess(taskId, user.getUserId(), false);
        return Result.ok(taskService.listObservationsByTask(taskId));
    }

    // ============== 样点 / 样线 ==============

    /**
     * POST /api/task/{taskId}/site 在草稿任务下新增一个样点/样线。
     * @param taskId 任务 ID（路径参数），会回填到请求体对象上
     * @param site 请求体里的样点信息（名称、经纬度、半径、序号等）
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为保存后的 FieldSurveySite（含生成的 siteId）
     */
    /** 新增样点 */
    @PostMapping("/{taskId}/site")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<FieldSurveySite> addSite(@PathVariable Integer taskId,
                                            @RequestBody FieldSurveySite site,
                                            HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        site.setTaskId(taskId);
        FieldSurveySite s = taskService.addSite(site, user.getUserId());
        return Result.ok("样点已添加", s);
    }

    /**
     * PUT /api/task/{taskId}/site/{siteId} 修改草稿任务下的样点/样线。
     * @param taskId 任务 ID（路径参数），会回填到请求体对象上
     * @param siteId 样点 ID（路径参数），会回填到请求体对象上
     * @param site 请求体里的待更新字段
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为更新后的 FieldSurveySite
     */
    /** 修改草稿任务下的样点/样线 */
    // 触发：任务详情页点击点位【编辑】时调用
    @PutMapping("/{taskId}/site/{siteId}")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<FieldSurveySite> updateSite(@PathVariable Integer taskId,
                                               @PathVariable Integer siteId,
                                               @RequestBody FieldSurveySite site,
                                               HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        site.setSiteId(siteId);
        site.setTaskId(taskId);
        return Result.ok("样点已更新", taskService.updateSite(site, user.getUserId()));
    }

    /**
     * DELETE /api/task/{taskId}/site/{siteId} 删除草稿任务下的样点/样线。
     * @param taskId 任务 ID（路径参数，用于路由定位）
     * @param siteId 样点 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为提示文案“样点已删除”
     */
    /** 删除草稿任务下的样点/样线 */
    // 触发：任务详情页点击点位【删除】时调用
    @DeleteMapping("/{taskId}/site/{siteId}")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<?> deleteSite(@PathVariable Integer taskId,
                                @PathVariable Integer siteId,
                                HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.deleteSite(siteId, user.getUserId());
        return Result.ok("样点已删除");
    }

    /**
     * GET /api/task/{taskId}/sites 查看任务的全部样点/样线。
     * @param taskId 任务 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户（先做权限校验）
     * @return Result.data 为 List&lt;FieldSurveySite&gt; 样点列表
     */
    /** 任务的所有样点/样线 */
    @GetMapping("/{taskId}/sites")
    public Result<List<FieldSurveySite>> sites(@PathVariable Integer taskId,
                                                HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.checkTaskAccess(taskId, user.getUserId(), false);
        return Result.ok(taskService.listSites(taskId));
    }

    /**
     * POST /api/task/{taskId}/check-gps 手机端（8 号）到点核验：判断当前定位是否在样点范围内。
     * @param taskId 任务 ID（路径参数）
     * @param lng 当前经度，必填
     * @param lat 当前纬度，必填
     * @param siteId 待核验的样点 ID，可选
     * @param planVersion 客户端持有的计划版本号，可选，用于判断计划是否过期
     * @param locPrecision 当前定位精度（米），可选
     * @param req 当前请求，用于从 Session 取登录用户（先做权限校验）
     * @return Result.data 为 Map：先放入 locate() 的判定字段（是否在范围内等），再合并 verifyPoint() 的版本/精度/点位明细
     */
    /** 8 号到点核验：返回范围、点位距离、半径、任务版本和定位精度明细 */
    @PostMapping("/{taskId}/check-gps")
    @RequireRole({"WORKER"})
    public Result<Map<String, Object>> checkGps(@PathVariable Integer taskId,
                                                  @RequestParam BigDecimal lng,
                                                  @RequestParam BigDecimal lat,
                                                  @RequestParam(required = false) Integer siteId,
                                                  @RequestParam(required = false) Integer planVersion,
                                                  @RequestParam(required = false) BigDecimal locPrecision,
                                                  HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.checkTaskAccess(taskId, user.getUserId(), false);
        // 保留主编排的 locate() 返回字段，同时补充 8 号需要的版本/精度/点位明细
        Map<String, Object> result = new java.util.LinkedHashMap<String, Object>(
                taskService.locate(taskId, lng, lat));
        result.putAll(taskService.verifyPoint(taskId, siteId, lng, lat,
                planVersion, locPrecision, user.getUserId()));
        return Result.ok(result);
    }

    // ============== 导出（CSV + UTF-8 BOM） ==============

    /**
     * POST /api/task/export/task 导出任务列表 CSV（UTF-8 BOM，Excel 直接打开不乱码）。
     * @param orgId 单位 ID，可选
     * @param areaId 作业区 ID，可选
     * @param subAreaId 分区 ID，可选
     * @param execMethod 执行方式，可选（如 人工/无人机）
     * @param executorId 执行人 ID，可选
     * @param status 任务状态，可选
     * @param startDate 开始日期，可选，格式 yyyy-MM-dd
     * @param endDate 结束日期，可选
     * @param speciesId 物种 ID，可选，只导出涉该物种的任务
     * @param req 当前请求，用于从 Session 取登录用户（决定数据范围）
     * @param resp 响应对象，直接写出 CSV 文件流
     * @throws IOException 写响应流出错
     */
    /** 任务 CSV 导出 */
    @PostMapping("/export/task")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public void exportTasks(@RequestParam(required = false) Integer orgId,
                             @RequestParam(required = false) Integer areaId,
                             @RequestParam(required = false) Integer subAreaId,
                             @RequestParam(required = false) String execMethod,
                             @RequestParam(required = false) Integer executorId,
                             @RequestParam(required = false) String status,
                             @RequestParam(required = false) String startDate,
                             @RequestParam(required = false) String endDate,
                             @RequestParam(required = false) Integer speciesId,
                             HttpServletRequest req,
                             HttpServletResponse resp) throws IOException {
        SysUser user = SessionUtil.requireUser(req);
        String filename = URLEncoder.encode("野外调查任务.csv", StandardCharsets.UTF_8.name()).replace("+", "%20");
        resp.setContentType("text/csv;charset=UTF-8");
        resp.setHeader("Content-Disposition", "attachment; filename=\"" + filename + "\"");
        try (OutputStream os = resp.getOutputStream()) {
            // UTF-8 BOM
            os.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});
            List<FieldTask> tasks = taskService.listForExport(orgId, areaId, subAreaId, execMethod,
                    executorId, status, startDate, endDate, speciesId, user.getUserId());
            taskService.writeTaskCsv(os, tasks);
        }
    }

    /**
     * POST /api/task/export/observation 导出观察记录 CSV（UTF-8 BOM，Excel 直接打开不乱码）。
     * @param taskId 任务 ID，可选，只导出某任务的观察记录
     * @param orgId 单位 ID，可选
     * @param areaId 作业区 ID，可选
     * @param subAreaId 分区 ID，可选
     * @param execMethod 执行方式，可选
     * @param executorId 观察人/执行人 ID，可选
     * @param speciesId 物种 ID，可选
     * @param startDate 开始日期，可选，格式 yyyy-MM-dd
     * @param endDate 结束日期，可选
     * @param req 当前请求，用于从 Session 取登录用户（决定数据范围）
     * @param resp 响应对象，直接写出 CSV 文件流
     * @throws IOException 写响应流出错
     */
    /** 观察记录 CSV 导出 */
    @PostMapping("/export/observation")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public void exportObservations(@RequestParam(required = false) Integer taskId,
                                    @RequestParam(required = false) Integer orgId,
                                    @RequestParam(required = false) Integer areaId,
                                    @RequestParam(required = false) Integer subAreaId,
                                    @RequestParam(required = false) String execMethod,
                                    @RequestParam(required = false) Integer executorId,
                                    @RequestParam(required = false) Integer speciesId,
                                    @RequestParam(required = false) String startDate,
                                    @RequestParam(required = false) String endDate,
                                    HttpServletRequest req,
                                    HttpServletResponse resp) throws IOException {
        SysUser user = SessionUtil.requireUser(req);
        String filename = URLEncoder.encode("观察记录.csv", StandardCharsets.UTF_8.name()).replace("+", "%20");
        resp.setContentType("text/csv;charset=UTF-8");
        resp.setHeader("Content-Disposition", "attachment; filename=\"" + filename + "\"");
        try (OutputStream os = resp.getOutputStream()) {
            // UTF-8 BOM
            os.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});
            List<BizObservation> obs = taskService.listObservationsForExport(
                    taskId, orgId, areaId, subAreaId, execMethod, executorId, speciesId,
                    startDate, endDate, user.getUserId());
            taskService.writeObservationCsv(os, obs);
        }
    }
}
