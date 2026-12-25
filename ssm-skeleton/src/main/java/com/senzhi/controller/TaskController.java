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

@RestController
@RequestMapping("/api/task")
public class TaskController extends BaseController {

    @Autowired private TaskService taskService;

    // 创建任务/保存草稿
    @PostMapping
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<FieldTask> create(@RequestBody FieldTask task,
                                     HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        FieldTask t = taskService.create(task, user.getUserId());
        return Result.ok("任务已创建", t);
    }

    // 筛选/只看我的任务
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

    // 查看详情
    @GetMapping("/{taskId}")
    public Result<FieldTask> detail(@PathVariable Integer taskId,
                                     HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.checkTaskAccess(taskId, user.getUserId(), false);
        return Result.ok(taskService.getById(taskId));
    }

    // 保存修改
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

    // 发布任务
    @PostMapping("/{taskId}/publish")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<?> publish(@PathVariable Integer taskId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.publish(taskId, user.getUserId());
        return Result.ok("任务已发布");
    }

    // 重开计划
    @PostMapping("/{taskId}/reopen")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<?> reopenPlan(@PathVariable Integer taskId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.reopenPlan(taskId, user.getUserId());
        return Result.ok("计划已重开，可修改点位后重新发布");
    }

    // 接收任务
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

    // 开始执行
    @PostMapping("/{taskId}/start")
    @RequireRole({"WORKER"})
    public Result<?> start(@PathVariable Integer taskId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.start(taskId, user.getUserId());
        return Result.ok("任务已开始");
    }

    // 提交验收
    @PostMapping("/{taskId}/submit")
    @RequireRole({"WORKER"})
    public Result<?> submit(@PathVariable Integer taskId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.submit(taskId, user.getUserId());
        return Result.ok("成果已提交，等待验收");
    }

    // 取消任务
    @PostMapping("/{taskId}/cancel")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<?> cancel(@PathVariable Integer taskId,
                             @RequestParam(required = false) String reason,
                             HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.cancel(taskId, reason, user.getUserId());
        return Result.ok("任务已取消");
    }

    // 验收通过
    @PostMapping("/{taskId}/accept-result")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<?> acceptResult(@PathVariable Integer taskId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.acceptResult(taskId, user.getUserId());
        return Result.ok("验收通过");
    }

    // 退回补正
    @PostMapping("/{taskId}/reject-result")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<?> rejectResult(@PathVariable Integer taskId,
                                   @RequestParam(required = false) String reason,
                                   HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.rejectResult(taskId, reason, user.getUserId());
        return Result.ok("已驳回成果");
    }

    // 分派任务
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

    @GetMapping("/{taskId}/executors")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<List<OrgMember>> executors(@PathVariable Integer taskId,
                                              HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return Result.ok(taskService.listEligibleExecutors(taskId, user.getUserId()));
    }

    @GetMapping("/{taskId}/assignments")
    public Result<List<FieldTaskAssignment>> assignments(@PathVariable Integer taskId,
                                                          HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.checkTaskAccess(taskId, user.getUserId(), false);
        return Result.ok(taskService.listAssignments(taskId));
    }

    // 提交异常申请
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

    @GetMapping("/{taskId}/exceptions")
    public Result<List<FieldTaskException>> exceptions(@PathVariable Integer taskId,
                                                        @RequestParam(required = false) String status,
                                                        HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.checkTaskAccess(taskId, user.getUserId(), false);
        return Result.ok(taskService.listExceptions(taskId, status));
    }

    // 批准/驳回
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

    // 验收检查
    @GetMapping("/{taskId}/acceptance-check")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<Map<String, Object>> acceptanceCheck(@PathVariable Integer taskId,
                                                        HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return Result.ok(taskService.acceptanceCheck(taskId, user.getUserId()));
    }

    // 执行要求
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

    @GetMapping("/{taskId}/acceptances")
    public Result<List<FieldTaskAcceptance>> acceptances(@PathVariable Integer taskId,
                                                          HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return Result.ok(taskService.listAcceptances(taskId, user.getUserId()));
    }

    // 保存架次
    @PostMapping("/{taskId}/flight")
    @RequireRole({"WORKER"})
    public Result<FieldDroneFlight> addFlight(@PathVariable Integer taskId,
                                               @RequestBody FieldDroneFlight flight,
                                               HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return Result.ok("架次已登记", taskService.addDroneFlight(taskId, flight, user.getUserId()));
    }

    // 编辑
    @PutMapping("/{taskId}/flight/{flightId}")
    @RequireRole({"WORKER"})
    public Result<FieldDroneFlight> updateFlight(@PathVariable Integer taskId,
                                                  @PathVariable Integer flightId,
                                                  @RequestBody FieldDroneFlight flight,
                                                  HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return Result.ok("架次已更新", taskService.updateDroneFlight(flightId, flight, user.getUserId()));
    }

    // 删除
    @DeleteMapping("/{taskId}/flight/{flightId}")
    @RequireRole({"WORKER"})
    public Result<?> deleteFlight(@PathVariable Integer taskId,
                                  @PathVariable Integer flightId,
                                  HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.deleteDroneFlight(flightId, user.getUserId());
        return Result.ok("架次已删除");
    }

    @GetMapping("/{taskId}/flights")
    public Result<List<FieldDroneFlight>> flights(@PathVariable Integer taskId,
                                                   HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return Result.ok(taskService.listDroneFlights(taskId, user.getUserId()));
    }

    // 采集进度
    @GetMapping("/{taskId}/collection-status")
    public Result<Map<String, Object>> collectionStatus(@PathVariable Integer taskId,
                                                         HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return Result.ok(taskService.collectionStatus(taskId, user.getUserId()));
    }

    @GetMapping("/stats")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<Map<String, Object>> stats(@RequestParam(required = false) Integer areaId,
                                              @RequestParam(required = false) String startDate,
                                              @RequestParam(required = false) String endDate,
                                              HttpServletRequest req) {
        SessionUtil.requireUser(req);
        return Result.ok(taskService.taskStats(areaId, startDate, endDate));
    }

    // 只看我的任务/筛选
    @GetMapping("/my")
    public Result<PageInfo<FieldTask>> myTasks(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return Result.ok(taskService.listMyTasks(user.getUserId(), status, pageNum, pageSize));
    }

    // 保存观察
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

    private java.time.LocalDate parseDate(String text) {
        if (text == null || text.trim().isEmpty()) return null;
        try {
            return java.time.LocalDate.parse(text.trim());
        } catch (java.time.format.DateTimeParseException e) {
            throw new BusinessException(400, "观察日期格式应为 yyyy-MM-dd");
        }
    }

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

    // 删除任务
    @DeleteMapping("/{taskId}")
    public Result<?> delete(@PathVariable Integer taskId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.deleteTask(taskId, user.getUserId());
        return Result.ok("任务已删除");
    }

    // 批量删除/删除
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

    @GetMapping("/{taskId}/observations")
    public Result<List<BizObservation>> observations(@PathVariable Integer taskId,
                                                     HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.checkTaskAccess(taskId, user.getUserId(), false);
        return Result.ok(taskService.listObservationsByTask(taskId));
    }

    // 保存点位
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

    // 编辑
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

    // 删除
    @DeleteMapping("/{taskId}/site/{siteId}")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<?> deleteSite(@PathVariable Integer taskId,
                                @PathVariable Integer siteId,
                                HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.deleteSite(siteId, user.getUserId());
        return Result.ok("样点已删除");
    }

    @GetMapping("/{taskId}/sites")
    public Result<List<FieldSurveySite>> sites(@PathVariable Integer taskId,
                                                HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.checkTaskAccess(taskId, user.getUserId(), false);
        return Result.ok(taskService.listSites(taskId));
    }

    // 核验到点距离/获取当前 GPS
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
        Map<String, Object> result = new java.util.LinkedHashMap<String, Object>(
                taskService.locate(taskId, lng, lat));
        result.putAll(taskService.verifyPoint(taskId, siteId, lng, lat,
                planVersion, locPrecision, user.getUserId()));
        return Result.ok(result);
    }

    // 导出任务 CSV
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
            os.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});
            List<FieldTask> tasks = taskService.listForExport(orgId, areaId, subAreaId, execMethod,
                    executorId, status, startDate, endDate, speciesId, user.getUserId());
            taskService.writeTaskCsv(os, tasks);
        }
    }

    // 导出观察 CSV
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
            os.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});
            List<BizObservation> obs = taskService.listObservationsForExport(
                    taskId, orgId, areaId, subAreaId, execMethod, executorId, speciesId,
                    startDate, endDate, user.getUserId());
            taskService.writeObservationCsv(os, obs);
        }
    }
}
