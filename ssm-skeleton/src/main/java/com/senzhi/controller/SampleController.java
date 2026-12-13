package com.senzhi.controller;

import com.github.pagehelper.PageInfo;
import com.senzhi.common.annotation.RequireRole;
import com.senzhi.common.result.BatchResult;
import com.senzhi.common.result.BusinessException;
import com.senzhi.common.result.PageResult;
import com.senzhi.common.result.Result;
import com.senzhi.common.web.BaseController;
import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.SampleView;
import com.senzhi.entity.SysUser;
import com.senzhi.service.SampleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

/**
 * 物种样本控制器 —— 管理“样本”（一张图片或一段音频以及它对应的物种）的增删改查、批量操作与统计。
 * <p>调用链：桌面端样本页、识图/知音结果页、野外采集页、图鉴详情页 → 本类 → SampleService → SampleMapper → biz_sample、biz_file、
 * biz_species、field_work_area 等表（列表查询走 SampleView 视图对象，已把物种名、文件名等拼好）。</p>
 * <p>权限：查询、保存、更新、删除等接口只要求已登录（方法内 SessionUtil.requireUser），游客不可访问；
 * 批量关联物种接口额外标注 @RequireRole({"EXPERT", "ADMIN", "SUPER_ADMIN"})，只有专家和管理员能给样本定种。</p>
 * <p>作者：森知团队</p>
 */
/**
 * 物种样本接口。
 * 供桌面样本页、识图/知音（2 号）、野外采集（8 号）、图鉴（3 号）共用。
 */
@RestController
@RequestMapping("/api/sample")
public class SampleController extends BaseController {

    @Autowired private SampleService sampleService;

    /**
     * GET /api/sample/list 按多个条件分页查询样本。
     * @param speciesId 物种 ID，可选，只看某个物种的样本
     * @param unidentified 是否只看未鉴定样本，可选，true 表示待鉴定
     * @param mediaType 媒体类型，可选（IMAGE 图片 / AUDIO 音频）
     * @param keyword 关键字，可选，模糊搜索物种名或文件名
     * @param orgId 单位 ID，可选
     * @param creatorId 上传/采集人 ID，可选
     * @param startDate 采集开始日期，可选，格式 yyyy-MM-dd
     * @param endDate 采集结束日期，可选
     * @param pageNum 页码，从 1 开始，默认 1
     * @param pageSize 每页条数，默认 10
     * @return Result.data 为 PageResult，字段含 total、pageNum、pageSize、pages 与 list（SampleView 列表：样本 ID、文件信息、物种名、采集地、采集时间等）
     */
    /** 条件分页列表 */
    @GetMapping("/list")
    public Result<PageResult<SampleView>> list(
            @RequestParam(required = false) Integer speciesId,
            @RequestParam(required = false) Boolean unidentified,
            @RequestParam(required = false) String mediaType,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer orgId,
            @RequestParam(required = false) Integer creatorId,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        PageInfo<SampleView> info = sampleService.list(speciesId, unidentified, mediaType,
                keyword, orgId, creatorId, startDate, endDate, pageNum, pageSize);
        return toPage(info.getList());
    }

    /**
     * GET /api/sample/{sampleId} 查看单个样本详情。
     * @param sampleId 样本 ID（路径参数）
     * @return Result.data 为 SampleView（含物种信息、文件路径、采集时间地点、上传人等）
     */
    /** 详情 */
    @GetMapping("/{sampleId}")
    public Result<SampleView> detail(@PathVariable Integer sampleId) {
        return Result.ok(sampleService.detail(sampleId));
    }

    /**
     * POST /api/sample 新建样本（同一个 fileId 重复提交时复用已有样本，不重复插入）。
     * @param fileId 已上传文件的 ID，必填（照片/录音）
     * @param speciesId 物种 ID，可选；为空表示待鉴定
     * @param mediaType 媒体类型，可选；不传时由 Service 按文件类型推断
     * @param workAreaId 采集所在作业区 ID，可选
     * @param sourceObsId 来源观测记录 ID，可选（从野外观察记录派生出样本时使用）
     * @param collectedAt 采集时间，可选，字符串格式，由 Service 解析
     * @param orgId 所属单位 ID，可选
     * @param req 当前请求，用于从 Session 取登录用户作为上传人
     * @return Result.data 为样本 ID（Integer）
     */
    /** 保存（同一 fileId 复用已有样本） */
    @PostMapping
    public Result<Integer> save(@RequestParam Integer fileId,
                                @RequestParam(required = false) Integer speciesId,
                                @RequestParam(required = false) String mediaType,
                                @RequestParam(required = false) Integer workAreaId,
                                @RequestParam(required = false) Integer sourceObsId,
                                @RequestParam(required = false) String collectedAt,
                                @RequestParam(required = false) Integer orgId,
                                HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        Integer sampleId = sampleService.save(fileId, speciesId, mediaType,
                workAreaId, sourceObsId, collectedAt, orgId, user);
        return Result.ok("保存成功", sampleId);
    }

    /**
     * PUT /api/sample/{sampleId} 修改样本（改物种、改媒体类型、改作业区、改采集时间）。
     * <p>入参用字符串接收，便于区分“没传=保持原值”和“传空串=清空”两种情况。</p>
     * @param sampleId 样本 ID（路径参数）
     * @param speciesId 物种 ID 字符串，可选；null 表示不改
     * @param mediaType 媒体类型，可选
     * @param workAreaId 作业区 ID 字符串，可选；null 表示不改
     * @param collectedAt 采集时间字符串，可选
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为提示文案“更新成功”
     * @throws BusinessException 400 数字参数格式不合法（speciesId 或 workAreaId 不是整数）
     */
    /** 更新（改物种、改介质、改采集信息；未传的字段保持原值，传空串表示清空） */
    @PutMapping("/{sampleId}")
    public Result<?> update(@PathVariable Integer sampleId,
                            @RequestParam(required = false) String speciesId,
                            @RequestParam(required = false) String mediaType,
                            @RequestParam(required = false) String workAreaId,
                            @RequestParam(required = false) String collectedAt,
                            HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        boolean speciesProvided = speciesId != null;
        boolean areaProvided = workAreaId != null;
        sampleService.update(sampleId,
                toInteger(speciesId, "speciesId"), speciesProvided,
                mediaType,
                toInteger(workAreaId, "workAreaId"), areaProvided,
                collectedAt, user);
        return Result.ok("更新成功");
    }

    /** 私有辅助：把字符串参数转成整数，null/空串返回 null，非法值抛 400，用于区分“未传”和“传空”。 */
    /** 数字参数转换：null/空串 → null，非法值 → 400 */
    private Integer toInteger(String raw, String field) {
        if (raw == null || raw.trim().isEmpty()) return null;
        try {
            return Integer.valueOf(raw.trim());
        } catch (NumberFormatException e) {
            throw new BusinessException(400, field + " 必须是整数");
        }
    }

    /**
     * DELETE /api/sample/{sampleId} 逻辑删除样本（只打删除标记，不物理删数据）。
     * @param sampleId 样本 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户（Service 校验是否有权删）
     * @return Result.data 为提示文案“删除成功”
     */
    /** 逻辑删除 */
    @DeleteMapping("/{sampleId}")
    public Result<?> delete(@PathVariable Integer sampleId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        sampleService.delete(sampleId, user);
        return Result.ok("删除成功");
    }

    /**
     * POST /api/sample/batch-delete 批量逻辑删除样本。
     * @param ids 要删除的样本 ID 列表（表单参数 ids 可重复传）
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为 BatchResult（成功条数 + 每条失败原因，如无权删除）
     */
    /** 批量删除：ids 以重复参数传递，如 ids=1&ids=2 */
    @PostMapping("/batch-delete")
    public Result<BatchResult> batchDelete(@RequestParam("ids") List<Integer> ids,
                                           HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return Result.ok(sampleService.batchDelete(ids, user));
    }

    /**
     * POST /api/sample/batch-assign 批量把多条样本关联到同一个物种（专家定种）。
     * @param ids 样本 ID 列表（表单参数 ids）
     * @param speciesId 目标物种 ID，必填
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为实际更新成功的条数（Integer）
     */
    /** 批量关联物种 */
    @PostMapping("/batch-assign")
    @RequireRole({"EXPERT", "ADMIN", "SUPER_ADMIN"})
    public Result<Integer> batchAssign(@RequestParam("ids") List<Integer> ids,
                                       @RequestParam Integer speciesId,
                                       HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        int n = sampleService.batchAssign(ids, speciesId, user);
        return Result.ok("已关联 " + n + " 条", n);
    }

    /**
     * GET /api/sample/by-species/{speciesId} 取某个物种的全部样本（图鉴详情页展示用）。
     * @param speciesId 物种 ID（路径参数）
     * @return Result.data 为 List&lt;SampleView&gt;，是该物种下未删除的样本
     */
    /** 给 3 号图鉴详情用：按物种查样本 */
    @GetMapping("/by-species/{speciesId}")
    public Result<List<SampleView>> bySpecies(@PathVariable Integer speciesId) {
        return Result.ok(sampleService.listBySpecies(speciesId));
    }

    /**
     * POST /api/sample/link-observation 把样本关联到一条野外观察记录（一份样本可被多条观察引用）。
     * @param sampleId 样本 ID（表单参数）
     * @param obsId 观察记录 ID（表单参数）
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为提示文案“已关联观察记录”
     */
    /** 给 8 号用：样本关联观察记录（一份样本可被多条观察引用） */
    @PostMapping("/link-observation")
    public Result<?> linkObservation(@RequestParam Integer sampleId,
                                     @RequestParam Integer obsId,
                                     HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        sampleService.linkObservation(sampleId, obsId, user);
        return Result.ok("已关联观察记录");
    }

    /**
     * GET /api/sample/stats/media 按媒体类型聚合样本数（图片/音频各多少）。
     * @return Result.data 为 Map，含 image、audio 等计数键（具体键见 SampleService.mediaStats 实现）
     */
    /** 按介质聚合 */
    @GetMapping("/stats/media")
    public Result<Map<String, Object>> mediaStats() {
        return Result.ok(sampleService.mediaStats());
    }

    /**
     * GET /api/sample/stats/species 按物种聚合样本数（没有样本的物种也会出现，计数为 0）。
     * @return Result.data 为列表，每项含物种标识、物种名及图片/音频/总样本数等统计字段
     */
    /** 按物种聚合（无样本物种也会返回，计数为 0） */
    @GetMapping("/stats/species")
    public Result<List<Map<String, Object>>> speciesStats() {
        return Result.ok(sampleService.speciesStats());
    }
}
