package com.senzhi.controller;

import com.github.pagehelper.PageInfo;
import com.senzhi.common.result.Result;
import com.senzhi.common.web.BaseController;
import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.IdentifyResult;
import com.senzhi.entity.IdentifyTask;
import com.senzhi.entity.SysUser;
import com.senzhi.service.IdentifyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 识图 / 知音 Controller —— 四种任务类型 */
@RestController
@RequestMapping("/api/identify")
public class IdentifyController extends BaseController {

    @Autowired private IdentifyService identifyService;

    /** 提交识别任务 */
    @PostMapping("/submit")
    public Result<Map<String, Object>> submit(@RequestParam String mediaType,
                                               @RequestParam String subType,
                                               @RequestParam Integer fileId,
                                               HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        IdentifyTask task = identifyService.createTask(user.getUserId(), mediaType, subType, fileId);
        Map<String, Object> result = identifyService.runIdentification(task.getTaskId());
        return Result.ok("识别完成（模拟模式）", result);
    }

    /** 识别结果转观察记录 */
    @PostMapping("/convert-observation")
    public Result<Integer> convert(@RequestParam Integer resultId,
                                    @RequestParam String obsDate,
                                    @RequestParam BigDecimal lng,
                                    @RequestParam BigDecimal lat,
                                    @RequestParam(required = false) String habitat,
                                    @RequestParam(required = false) String description,
                                    HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        Integer obsId = identifyService.convertToObservation(
            user.getUserId(), resultId, obsDate, lng, lat, habitat, description);
        return Result.ok("观察记录已创建", obsId);
    }

    /** 我的识别历史。路径必须写在 /task/{taskId} 前面，否则 list 会被当成任务编号 */
    @GetMapping("/task/list")
    public Result<PageInfo<IdentifyTask>> taskList(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String status,
            HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        List<IdentifyTask> tasks = identifyService.listByUser(user.getUserId(), status, pageNum, pageSize);
        return Result.ok(new PageInfo<IdentifyTask>(tasks));
    }

    /** 我的识别历史 */
    @GetMapping("/list")
    public Result<List<IdentifyTask>> myList(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String status,
            HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return Result.ok(identifyService.listByUser(user.getUserId(), status, pageNum, pageSize));
    }

    /** 任务详情 + 结果 */
    @GetMapping("/task/{taskId:\\d+}")
    public Result<Map<String, Object>> detail(@PathVariable Integer taskId) {
        Map<String, Object> m = new HashMap<>();
        m.put("task", identifyService.getTask(taskId));
        m.put("results", identifyService.getResultsByTask(taskId));
        return Result.ok(m);
    }
}
