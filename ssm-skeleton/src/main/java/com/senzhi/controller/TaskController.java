package com.senzhi.controller;

import com.github.pagehelper.PageInfo;
import com.senzhi.common.result.Result;
import com.senzhi.common.web.BaseController;
import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.BizObservation;
import com.senzhi.entity.FieldSurveySite;
import com.senzhi.entity.FieldTask;
import com.senzhi.entity.SysUser;
import com.senzhi.service.TaskService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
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
        SessionUtil.requireUser(req);
        PageInfo<FieldTask> info = taskService.list(
            orgId, executorId, status, pageNum, pageSize);
        return Result.ok(info);
    }

    /** 任务详情 */
    @GetMapping("/{taskId}")
    public Result<FieldTask> detail(@PathVariable Integer taskId,
                                     HttpServletRequest req) {
        SessionUtil.requireUser(req);
        return Result.ok(taskService.getById(taskId));
    }

    /** 更新任务（仅 DRAFT 状态可修改） */
    @PutMapping("/{taskId}")
    public Result<?> update(@PathVariable Integer taskId,
                             @RequestBody FieldTask task,
                             HttpServletRequest req) {
        SessionUtil.requireUser(req);
        task.setTaskId(taskId);
        taskService.update(task);
        return Result.ok();
    }

    // ============== 任务状态流转 ==============

    /** 发布（DRAFT/TO_ACCEPT → TO_ACCEPT） */
    @PostMapping("/{taskId}/publish")
    public Result<?> publish(@PathVariable Integer taskId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.publish(taskId, user.getUserId());
        return Result.ok("任务已发布");
    }

    /** 执行人接单/指派（TO_ACCEPT → TO_START） */
    @PostMapping("/{taskId}/accept")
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
    public Result<?> start(@PathVariable Integer taskId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.start(taskId, user.getUserId());
        return Result.ok("任务已开始");
    }

    /** 提交成果（IN_PROGRESS / NEED_FIX → TO_ACCEPTANCE） */
    @PostMapping("/{taskId}/submit")
    public Result<?> submit(@PathVariable Integer taskId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.submit(taskId, user.getUserId());
        return Result.ok("成果已提交，等待验收");
    }

    /** 取消任务 */
    @PostMapping("/{taskId}/cancel")
    public Result<?> cancel(@PathVariable Integer taskId,
                             @RequestParam(required = false) String reason,
                             HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.cancel(taskId, reason, user.getUserId());
        return Result.ok("任务已取消");
    }

    /** 验收通过（TO_ACCEPTANCE → COMPLETED） */
    @PostMapping("/{taskId}/accept-result")
    public Result<?> acceptResult(@PathVariable Integer taskId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.acceptResult(taskId, user.getUserId());
        return Result.ok("验收通过");
    }

    /** 验收驳回（TO_ACCEPTANCE → NEED_FIX） */
    @PostMapping("/{taskId}/reject-result")
    public Result<?> rejectResult(@PathVariable Integer taskId,
                                   @RequestParam(required = false) String reason,
                                   HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        taskService.rejectResult(taskId, reason, user.getUserId());
        return Result.ok("已驳回成果");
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

    /** 提交观察记录 */
    @PostMapping("/{taskId}/observe")
    public Result<BizObservation> observe(@PathVariable Integer taskId,
                                           @RequestParam BigDecimal lng,
                                           @RequestParam BigDecimal lat,
                                           @RequestParam(required = false) Integer speciesId,
                                           @RequestParam(required = false) String tentativeName,
                                           @RequestParam(required = false) String description,
                                           HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        BizObservation obs = taskService.submitObservation(
                taskId, user.getUserId(), lng, lat, speciesId, tentativeName, description);
        return Result.ok("观察记录已提交", obs);
    }

    /** 任务的观察记录列表 */
    @GetMapping("/{taskId}/observations")
    public Result<List<BizObservation>> observations(@PathVariable Integer taskId,
                                                     HttpServletRequest req) {
        SessionUtil.requireUser(req);
        return Result.ok(taskService.listObservationsByTask(taskId));
    }

    // ============== 样点 / 样线 ==============

    /** 新增样点 */
    @PostMapping("/{taskId}/site")
    public Result<FieldSurveySite> addSite(@PathVariable Integer taskId,
                                            @RequestBody FieldSurveySite site,
                                            HttpServletRequest req) {
        SessionUtil.requireUser(req);
        site.setTaskId(taskId);
        FieldSurveySite s = taskService.addSite(site);
        return Result.ok("样点已添加", s);
    }

    /** 任务的所有样点/样线 */
    @GetMapping("/{taskId}/sites")
    public Result<List<FieldSurveySite>> sites(@PathVariable Integer taskId,
                                                HttpServletRequest req) {
        SessionUtil.requireUser(req);
        return Result.ok(taskService.listSites(taskId));
    }

    /** GPS 签到校验（简化版：判断是否在作业区中心 5km 范围内） */
    @PostMapping("/{taskId}/check-gps")
    public Result<Map<String, Object>> checkGps(@PathVariable Integer taskId,
                                                  @RequestParam BigDecimal lng,
                                                  @RequestParam BigDecimal lat,
                                                  HttpServletRequest req) {
        SessionUtil.requireUser(req);
        boolean inRange = taskService.checkGps(taskId, lng, lat);
        Map<String, Object> m = new HashMap<>();
        m.put("inRange", inRange);
        return Result.ok(m);
    }

    // ============== 导出（CSV + UTF-8 BOM） ==============

    /** 任务 CSV 导出 */
    @PostMapping("/export/task")
    public void exportTasks(@RequestParam(required = false) Integer orgId,
                             @RequestParam(required = false) Integer executorId,
                             @RequestParam(required = false) String status,
                             HttpServletRequest req,
                             HttpServletResponse resp) throws IOException {
        SessionUtil.requireUser(req);
        String filename = URLEncoder.encode("野外调查任务.csv", StandardCharsets.UTF_8.name()).replace("+", "%20");
        resp.setContentType("text/csv;charset=UTF-8");
        resp.setHeader("Content-Disposition", "attachment; filename=\"" + filename + "\"");
        try (OutputStream os = resp.getOutputStream()) {
            // UTF-8 BOM
            os.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});
            List<FieldTask> tasks = taskService.listForExport(orgId, executorId, status);
            taskService.writeTaskCsv(os, tasks);
        }
    }

    /** 观察记录 CSV 导出 */
    @PostMapping("/export/observation")
    public void exportObservations(@RequestParam(required = false) Integer taskId,
                                    @RequestParam(required = false) Integer orgId,
                                    HttpServletRequest req,
                                    HttpServletResponse resp) throws IOException {
        SessionUtil.requireUser(req);
        String filename = URLEncoder.encode("观察记录.csv", StandardCharsets.UTF_8.name()).replace("+", "%20");
        resp.setContentType("text/csv;charset=UTF-8");
        resp.setHeader("Content-Disposition", "attachment; filename=\"" + filename + "\"");
        try (OutputStream os = resp.getOutputStream()) {
            // UTF-8 BOM
            os.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});
            List<BizObservation> obs = taskService.listObservationsForExport(taskId, orgId);
            taskService.writeObservationCsv(os, obs);
        }
    }
}
