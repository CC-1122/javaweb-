package com.senzhi.controller;

import com.github.pagehelper.PageInfo;
import com.senzhi.common.annotation.RequireRole;
import com.senzhi.common.result.BatchResult;
import com.senzhi.common.result.BusinessException;
import com.senzhi.common.result.PageResult;
import com.senzhi.common.result.Result;
import com.senzhi.common.web.BaseController;
import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.PublicSampleView;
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
 * 物种样本接口。
 * 供桌面样本页、识图/知音（2 号）、野外采集（8 号）、图鉴（3 号）共用。
 */
@RestController
@RequestMapping("/api/sample")
public class SampleController extends BaseController {

    @Autowired private SampleService sampleService;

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

    /** 详情 */
    @GetMapping("/{sampleId}")
    public Result<SampleView> detail(@PathVariable Integer sampleId) {
        return Result.ok(sampleService.detail(sampleId));
    }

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

    /** 数字参数转换：null/空串 → null，非法值 → 400 */
    private Integer toInteger(String raw, String field) {
        if (raw == null || raw.trim().isEmpty()) return null;
        try {
            return Integer.valueOf(raw.trim());
        } catch (NumberFormatException e) {
            throw new BusinessException(400, field + " 必须是整数");
        }
    }

    /** 逻辑删除 */
    @DeleteMapping("/{sampleId}")
    public Result<?> delete(@PathVariable Integer sampleId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        sampleService.delete(sampleId, user);
        return Result.ok("删除成功");
    }

    /** 批量删除：ids 以重复参数传递，如 ids=1&ids=2 */
    @PostMapping("/batch-delete")
    public Result<BatchResult> batchDelete(@RequestParam("ids") List<Integer> ids,
                                           HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return Result.ok(sampleService.batchDelete(ids, user));
    }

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

    /** 给 3 号图鉴详情用：按物种查样本 */
    @GetMapping("/by-species/{speciesId}")
    public Result<List<PublicSampleView>> bySpecies(@PathVariable Integer speciesId) {
        return Result.ok(sampleService.listBySpecies(speciesId));
    }

    /** 给 8 号用：样本关联观察记录（一份样本可被多条观察引用） */
    @PostMapping("/link-observation")
    public Result<?> linkObservation(@RequestParam Integer sampleId,
                                     @RequestParam Integer obsId,
                                     HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        sampleService.linkObservation(sampleId, obsId, user);
        return Result.ok("已关联观察记录");
    }

    /** 按介质聚合 */
    @GetMapping("/stats/media")
    public Result<Map<String, Object>> mediaStats() {
        return Result.ok(sampleService.mediaStats());
    }

    /** 按物种聚合（无样本物种也会返回，计数为 0） */
    @GetMapping("/stats/species")
    public Result<List<Map<String, Object>>> speciesStats() {
        return Result.ok(sampleService.speciesStats());
    }
}
