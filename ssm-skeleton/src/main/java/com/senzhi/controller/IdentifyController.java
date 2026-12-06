package com.senzhi.controller;

import com.senzhi.common.result.Result;
import com.senzhi.common.result.PageResult;
import com.senzhi.common.result.BatchResult;
import com.senzhi.common.result.BusinessException;
import com.senzhi.common.web.BaseController;
import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.IdentifyResult;
import com.senzhi.entity.IdentifyTask;
import com.senzhi.entity.SysUser;
import com.senzhi.service.IdentifyService;
import com.senzhi.mapper.BizVerificationMapper;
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
    @Autowired private BizVerificationMapper verificationMapper;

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
                                    @RequestParam(defaultValue = "MANUAL") String locSource,
                                    @RequestParam(required = false) BigDecimal locPrecision,
                                    HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        Integer obsId = identifyService.convertToObservation(
            user.getUserId(), resultId, obsDate, lng, lat, habitat, description, locSource, locPrecision);
        return Result.ok("观察记录已创建", obsId);
    }

    /** 我的识别历史 */
    @GetMapping("/list")
    public Result<PageResult<IdentifyTask>> myList(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String mediaType,
            @RequestParam(required = false) String status,
            HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return toPage(identifyService.listByUser(user.getUserId(), mediaType, status, pageNum, pageSize));
    }

    /** 兼容旧页面路径，同时保持统一分页结构。 */
    @GetMapping("/task/list")
    public Result<PageResult<IdentifyTask>> myListAlias(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String status,
            HttpServletRequest req) {
        return myList(pageNum, pageSize, null, status, req);
    }

    /** 任务详情 + 结果 */
    @GetMapping("/task/{taskId}")
    public Result<Map<String, Object>> detail(@PathVariable Integer taskId,
                                               HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        IdentifyTask task = identifyService.getOwnedTask(user.getUserId(), taskId);
        Map<String, Object> m = new HashMap<>();
        m.put("task", task);
        List<IdentifyResult> results = identifyService.getResultsByTask(taskId);
        m.put("results", results);
        Map<Integer, Object> reviews = new HashMap<Integer, Object>();
        for (IdentifyResult result : results) {
            reviews.put(result.getResultId(), verificationMapper.selectList("IDENTIFY", result.getResultId(), null));
        }
        m.put("reviews", reviews);
        return Result.ok(m);
    }

    /** 失败任务重新执行模拟服务，不产生额外上传记录。 */
    @PostMapping("/task/{taskId}/retry")
    public Result<Map<String, Object>> retry(@PathVariable Integer taskId,
                                              HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        IdentifyTask task = identifyService.getOwnedTask(user.getUserId(), taskId);
        if (!"FAILED".equals(task.getStatus())) {
            return Result.badRequest("只有失败任务可以重试");
        }
        return Result.ok(identifyService.runIdentification(taskId));
    }

    /** 使用同一本人附件创建新任务，保留历史结果。 */
    @PostMapping("/task/{taskId}/resubmit")
    public Result<Map<String, Object>> resubmit(@PathVariable Integer taskId,
                                                 HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        IdentifyTask old = identifyService.getOwnedTask(user.getUserId(), taskId);
        IdentifyTask created = identifyService.createTask(user.getUserId(), old.getMediaType(), old.getSubType(), old.getFileId());
        return Result.ok("已创建新的识别任务", identifyService.runIdentification(created.getTaskId()));
    }

    @PostMapping("/task/batch-delete")
    public Result<BatchResult> batchDelete(@RequestParam("ids") List<Integer> ids,
                                            HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        BatchResult result = new BatchResult();
        for (Integer id : ids) {
            try {
                identifyService.deleteOwnedTask(user.getUserId(), id);
                result.success();
            } catch (BusinessException e) {
                result.fail(id, e.getMessage());
            }
        }
        return Result.ok(result);
    }

    @PostMapping("/result/{resultId}/question")
    public Result<Integer> askWithAttachment(@PathVariable Integer resultId,
                                              @RequestParam(required = false) String background,
                                              HttpServletRequest req) {
        Integer questionId = identifyService.askWithAttachment(SessionUtil.requireUser(req).getUserId(),
                resultId, background, req.getContextPath());
        return Result.ok("已提交私密专家问题", questionId);
    }

    /** 用户申请专家复核，不覆盖机器识别结果。 */
    @PostMapping("/result/{resultId}/request-verification")
    public Result<?> requestVerification(@PathVariable Integer resultId,
                                         @RequestParam(required = false) String background,
                                         HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        identifyService.requestVerification(user.getUserId(), resultId, background);
        return Result.ok("专家复核申请已提交");
    }

    /** 删除本人识别历史；已有专家结论的记录保留审计依据。 */
    @DeleteMapping("/task/{taskId}")
    public Result<?> delete(@PathVariable Integer taskId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        identifyService.deleteOwnedTask(user.getUserId(), taskId);
        return Result.ok("识别记录已归档");
    }
}
