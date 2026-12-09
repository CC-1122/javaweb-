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

/** 野外调查任务 Controller —— 任务全流程 + 样点 + 验收 + 导出 */
@RestController
@RequestMapping("/api/task")
public class TaskController extends BaseController {

    @Autowired private TaskService taskService;

    // ============== 任务基础 CRUD ==============

    /** 创建任务（状态 DRAFT） */
    @PostMapping
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<FieldTask> create(@RequestBody FieldTask task,
                                     HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        FieldTask t = taskService.create(task, user.getUserId());
        return Result.ok("任务已创建", t);
    }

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

    /** 任务详情 */
    @GetMapping("/{taskId}")
    public Result<FieldTask> detail(@PathVariable Integer taskId,
                                     HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.checkTaskAccess(taskId, user.getUserId(), false);
        return Result.ok(taskService.getById(taskId));
    }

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

    /** 发布（DRAFT/TO_ACCEPT → TO_ACCEPT） */
    @PostMapping("/{taskId}/publish")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<?> publish(@PathVariable Integer taskId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.publish(taskId, user.getUserId());
        return Result.ok("任务已发布");
    }

    /** 重开计划（TO_ACCEPT → DRAFT），修改后可重新发布并升版 */
    @PostMapping("/{taskId}/reopen")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<?> reopenPlan(@PathVariable Integer taskId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.reopenPlan(taskId, user.getUserId());
        return Result.ok("计划已重开，可修改点位后重新发布");
    }

    /** 执行人接单/指派（TO_ACCEPT → TO_START） */
    @PostMapping("/{taskId}/accept")
    @RequireRole({"WORKER", "ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<?> accept(@PathVariable Integer taskId,
                             @RequestParam(required = false) Integer executorId,
                             HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        Integer target = executorId != null ? executorId : user.getUserId();
        taskService.accept(taskId, target, user.getUserId());
        return Result.ok("已分配执行人");
    }

    /** 开始执行（TO_START → IN_PROGRESS） */
    @PostMapping("/{taskId}/start")
    @RequireRole({"WORKER", "ADMIN", "SUPER_ADMIN"})
    public Result<?> start(@PathVariable Integer taskId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.start(taskId, user.getUserId());
        return Result.ok("任务已开始");
    }

    /** 提交成果（IN_PROGRESS / NEED_FIX → TO_ACCEPTANCE） */
    @PostMapping("/{taskId}/submit")
    @RequireRole({"WORKER", "ADMIN", "SUPER_ADMIN"})
    public Result<?> submit(@PathVariable Integer taskId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.submit(taskId, user.getUserId());
        return Result.ok("成果已提交，等待验收");
    }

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

    /** 验收通过（TO_ACCEPTANCE → COMPLETED） */
    @PostMapping("/{taskId}/accept-result")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<?> acceptResult(@PathVariable Integer taskId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.acceptResult(taskId, user.getUserId());
        return Result.ok("验收通过");
    }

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

    /** 作业人员提交手工补位/漏点申请 */
    // 触发：任务进行中/需补正时，作业人员在详情页点击【提交异常申请】
    @PostMapping("/{taskId}/exception")
    @RequireRole({"WORKER", "ADMIN", "SUPER_ADMIN"})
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

    /** 验收前检查：必到点、照片数量、已批准例外 */
    // 触发：任务待验收时，管理者在详情页点击【验收检查】
    @GetMapping("/{taskId}/acceptance-check")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<Map<String, Object>> acceptanceCheck(@PathVariable Integer taskId,
                                                        HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return Result.ok(taskService.acceptanceCheck(taskId, user.getUserId()));
    }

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

    /** 验收历史：PASS / REJECT 记录 */
    // 触发：打开任务详情页时自动加载验收历史
    @GetMapping("/{taskId}/acceptances")
    public Result<List<FieldTaskAcceptance>> acceptances(@PathVariable Integer taskId,
                                                          HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return Result.ok(taskService.listAcceptances(taskId, user.getUserId()));
    }

    /** 无人机架次：登记 */
    // 触发：无人机任务详情页点击【保存架次】
    @PostMapping("/{taskId}/flight")
    @RequireRole({"WORKER", "ADMIN", "SUPER_ADMIN"})
    public Result<FieldDroneFlight> addFlight(@PathVariable Integer taskId,
                                               @RequestBody FieldDroneFlight flight,
                                               HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return Result.ok("架次已登记", taskService.addDroneFlight(taskId, flight, user.getUserId()));
    }

    /** 无人机架次：修改 */
    // 触发：无人机任务详情页点击架次【编辑】时调用
    @PutMapping("/{taskId}/flight/{flightId}")
    @RequireRole({"WORKER", "ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<FieldDroneFlight> updateFlight(@PathVariable Integer taskId,
                                                  @PathVariable Integer flightId,
                                                  @RequestBody FieldDroneFlight flight,
                                                  HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return Result.ok("架次已更新", taskService.updateDroneFlight(flightId, flight, user.getUserId()));
    }

    /** 无人机架次：删除 */
    // 触发：无人机任务详情页点击架次【删除】时调用
    @DeleteMapping("/{taskId}/flight/{flightId}")
    @RequireRole({"WORKER", "ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<?> deleteFlight(@PathVariable Integer taskId,
                                  @PathVariable Integer flightId,
                                  HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.deleteDroneFlight(flightId, user.getUserId());
        return Result.ok("架次已删除");
    }

    /** 无人机架次：列表 */
    // 触发：打开无人机任务详情页时自动加载架次列表
    @GetMapping("/{taskId}/flights")
    public Result<List<FieldDroneFlight>> flights(@PathVariable Integer taskId,
                                                   HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return Result.ok(taskService.listDroneFlights(taskId, user.getUserId()));
    }

    /** 8 号采集状态：逐点返回是否到点、照片数、已批准例外 */
    // 触发：8 号手机端请求采集状态时调用（非本页面按钮）
    @GetMapping("/{taskId}/collection-status")
    public Result<Map<String, Object>> collectionStatus(@PathVariable Integer taskId,
                                                         HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return Result.ok(taskService.collectionStatus(taskId, user.getUserId()));
    }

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

    /** 提交观察记录（现场采集：日期、数量、生境、行为、定位与手工补位） */
    @PostMapping("/{taskId}/observe")
    @RequireRole({"WORKER", "ADMIN", "SUPER_ADMIN"})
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

    private java.time.LocalDate parseDate(String text) {
        if (text == null || text.trim().isEmpty()) return null;
        try {
            return java.time.LocalDate.parse(text.trim());
        } catch (java.time.format.DateTimeParseException e) {
            throw new BusinessException(400, "观察日期格式应为 yyyy-MM-dd");
        }
    }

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

    @DeleteMapping("/{taskId}")
    public Result<?> delete(@PathVariable Integer taskId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.deleteTask(taskId, user.getUserId());
        return Result.ok("任务已删除");
    }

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

    /** 任务的观察记录列表 */
    @GetMapping("/{taskId}/observations")
    public Result<List<BizObservation>> observations(@PathVariable Integer taskId,
                                                     HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.checkTaskAccess(taskId, user.getUserId(), false);
        return Result.ok(taskService.listObservationsByTask(taskId));
    }

    // ============== 样点 / 样线 ==============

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

    /** 任务的所有样点/样线 */
    @GetMapping("/{taskId}/sites")
    public Result<List<FieldSurveySite>> sites(@PathVariable Integer taskId,
                                                HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.checkTaskAccess(taskId, user.getUserId(), false);
        return Result.ok(taskService.listSites(taskId));
    }

    /** 8 号到点核验：返回范围、点位距离、半径、任务版本和定位精度明细 */
    @PostMapping("/{taskId}/check-gps")
    @RequireRole({"WORKER", "ORG_MGR", "ADMIN", "SUPER_ADMIN"})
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
