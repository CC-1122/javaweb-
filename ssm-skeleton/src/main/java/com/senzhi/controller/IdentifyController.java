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

/**
 * 识别任务控制器 —— 承接“识图”和“知音”（听声识别）四类识别任务的提交、查询、重试、转观察记录与专家复核申请。
 * <p>调用链：识图/知音页面 → 本类 → IdentifyService（调用识别算法/模型）→ IdentifyTaskMapper / IdentifyResultMapper / BizVerificationMapper
 * → identify_task、identify_result、biz_verification、biz_observation 等表。</p>
 * <p>权限：未加 @RequireRole，但所有接口都要求已登录（SessionUtil.requireUser），并且任务详情、重试、删除等都通过
 * getOwnedTask/deleteOwnedTask 校验“只能操作自己创建的任务”，游客无法使用。</p>
 * <p>作者：森知团队</p>
 */
/** 识图 / 知音 Controller —— 四种任务类型 */
@RestController
@RequestMapping("/api/identify")
public class IdentifyController extends BaseController {

    @Autowired private IdentifyService identifyService;
    @Autowired private BizVerificationMapper verificationMapper;

    /**
     * POST /api/identify/submit 新建识别任务并立刻同步执行识别，返回识别结果。
     * @param mediaType 媒体类型，必填（IMAGE 图片 / AUDIO 音频）
     * @param subType 任务子类型，必填（区分四类识别场景，如植物识图、鸟声识别等）
     * @param fileId 已上传文件 ID，必填
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为 Map，含识别任务与识别结果信息（具体键由 IdentifyService.runIdentification 组装）
     * @throws BusinessException 文件不存在、参数不合法等业务校验失败
     */
    /** 提交识别任务 */
    @PostMapping("/submit")
    public Result<Map<String, Object>> submit(@RequestParam String mediaType,
                                               @RequestParam String subType,
                                               @RequestParam Integer fileId,
                                               HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        IdentifyTask task = identifyService.createTask(user.getUserId(), mediaType, subType, fileId);
        Map<String, Object> result = identifyService.runIdentification(task.getTaskId());
        return Result.ok("识别完成", result);
    }

    /**
     * POST /api/identify/convert-observation 把一条识别结果转成野外观察记录。
     * @param resultId 识别结果 ID，必填
     * @param obsDate 观察日期，必填，格式 yyyy-MM-dd
     * @param lng 经度，必填
     * @param lat 纬度，必填
     * @param habitat 生境描述，可选
     * @param description 备注说明，可选
     * @param locSource 位置来源，默认 MANUAL（手工填写），也可为 GPS 等
     * @param locPrecision 定位精度（米），可选
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为新建的观察记录 ID（Integer）
     */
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

    /**
     * GET /api/identify/list 分页查询我自己的识别历史。
     * @param pageNum 页码，从 1 开始，默认 1
     * @param pageSize 每页条数，默认 10
     * @param mediaType 媒体类型，可选（IMAGE/AUDIO）
     * @param status 任务状态，可选（如 PENDING/SUCCESS/FAILED）
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为 PageResult，list 是 IdentifyTask 列表（任务编号、媒体类型、状态、创建时间等）
     */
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

    /**
     * GET /api/identify/task/list 旧路径兼容接口，等价于 /api/identify/list（只是不按 mediaType 过滤）。
     * @param pageNum 页码，从 1 开始，默认 1
     * @param pageSize 每页条数，默认 10
     * @param status 任务状态，可选
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为 PageResult，list 是 IdentifyTask 列表
     */
    /** 兼容旧页面路径，同时保持统一分页结构。 */
    @GetMapping("/task/list")
    public Result<PageResult<IdentifyTask>> myListAlias(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String status,
            HttpServletRequest req) {
        return myList(pageNum, pageSize, null, status, req);
    }

    /**
     * GET /api/identify/task/{taskId} 查看任务详情：任务信息 + 全部识别结果 + 每个结果的专家复核记录。
     * @param taskId 识别任务 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户（校验任务归属）
     * @return Result.data 为 Map：task（IdentifyTask）、results（List&lt;IdentifyResult&gt;）、
     *         reviews（Map，key 是结果 ID，value 是该结果的专家复核记录列表）
     * @throws BusinessException 任务不存在或不属于当前用户
     */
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

    /**
     * POST /api/identify/task/{taskId}/retry 继续执行一个未完成的任务（复用原附件和任务编号）。
     * @param taskId 识别任务 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户（校验任务归属）
     * @return Result.data 为重新识别后的结果 Map；任务状态不是 PENDING/FAILED 时返回 400“只有待处理或失败的任务可以继续执行”
     */
    /** 继续未完成的任务，复用原附件和任务编号。 */
    @PostMapping("/task/{taskId}/retry")
    public Result<Map<String, Object>> retry(@PathVariable Integer taskId,
                                              HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        IdentifyTask task = identifyService.getOwnedTask(user.getUserId(), taskId);
        if (!"FAILED".equals(task.getStatus()) && !"PENDING".equals(task.getStatus())) {
            return Result.badRequest("只有待处理或失败的任务可以继续执行");
        }
        return Result.ok(identifyService.runIdentification(taskId));
    }

    /**
     * POST /api/identify/task/{taskId}/resubmit 用同一个附件再建一个新任务重新识别，历史结果保留。
     * @param taskId 作为模板的旧任务 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户（校验旧任务归属）
     * @return Result.data 为新任务的识别结果 Map
     */
    /** 使用同一本人附件创建新任务，保留历史结果。 */
    @PostMapping("/task/{taskId}/resubmit")
    public Result<Map<String, Object>> resubmit(@PathVariable Integer taskId,
                                                 HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        IdentifyTask old = identifyService.getOwnedTask(user.getUserId(), taskId);
        IdentifyTask created = identifyService.createTask(user.getUserId(), old.getMediaType(), old.getSubType(), old.getFileId());
        return Result.ok("已创建新的识别任务", identifyService.runIdentification(created.getTaskId()));
    }

    /**
     * POST /api/identify/task/batch-delete 批量删除我自己的识别任务（逐条校验，失败原因逐条返回）。
     * @param ids 识别任务 ID 列表（表单参数 ids）
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为 BatchResult（成功条数 + 每条失败原因）
     */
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

    /**
     * POST /api/identify/result/{resultId}/request-verification 对某条识别结果申请专家复核（不会覆盖机器识别结果）。
     * @param resultId 识别结果 ID（路径参数）
     * @param background 申请说明/背景，可选
     * @param req 当前请求，用于从 Session 取登录用户（校验结果归属）
     * @return Result.data 为提示文案“专家复核申请已提交”
     */
    /** 用户申请专家复核，不覆盖机器识别结果。 */
    @PostMapping("/result/{resultId}/request-verification")
    public Result<?> requestVerification(@PathVariable Integer resultId,
                                         @RequestParam(required = false) String background,
                                         HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        identifyService.requestVerification(user.getUserId(), resultId, background);
        return Result.ok("专家复核申请已提交");
    }

    /**
     * DELETE /api/identify/task/{taskId} 删除我的一条识别历史（已有专家结论的记录会保留审计依据）。
     * @param taskId 识别任务 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户（校验任务归属）
     * @return Result.data 为提示文案“识别记录已删除”
     */
    /** 删除本人识别历史；已有专家结论的记录保留审计依据。 */
    @DeleteMapping("/task/{taskId}")
    public Result<?> delete(@PathVariable Integer taskId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        identifyService.deleteOwnedTask(user.getUserId(), taskId);
        return Result.ok("识别记录已删除");
    }
}
