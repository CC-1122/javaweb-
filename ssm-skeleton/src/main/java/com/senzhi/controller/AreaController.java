package com.senzhi.controller;

import com.github.pagehelper.PageInfo;
import com.senzhi.common.result.Result;
import com.senzhi.common.web.BaseController;
import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.FieldSubArea;
import com.senzhi.entity.FieldWorkArea;
import com.senzhi.entity.SysUser;
import com.senzhi.service.AreaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

/** 作业区 / 分区 Controller */
@RestController
@RequestMapping("/api/area")
public class AreaController extends BaseController {

    @Autowired private AreaService areaService;

    /** 创建作业区 */
    @PostMapping
    public Result<FieldWorkArea> create(@RequestBody FieldWorkArea area,
                                         HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        area.setCreatorId(user.getUserId());
        FieldWorkArea a = areaService.create(area);
        return Result.ok("作业区已创建", a);
    }

    /** 作业区列表（支持 orgId + keyword + 分页） */
    @GetMapping("/list")
    public Result<PageInfo<FieldWorkArea>> list(
            @RequestParam(required = false) Integer orgId,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            HttpServletRequest req) {
        SessionUtil.requireUser(req);
        PageInfo<FieldWorkArea> info = areaService.list(orgId, keyword, pageNum, pageSize);
        return Result.ok(info);
    }

    /** 作业区详情 */
    @GetMapping("/{areaId}")
    public Result<FieldWorkArea> detail(@PathVariable Integer areaId,
                                         HttpServletRequest req) {
        SessionUtil.requireUser(req);
        return Result.ok(areaService.getById(areaId));
    }

    /** 更新作业区 */
    @PutMapping("/{areaId}")
    public Result<?> update(@PathVariable Integer areaId,
                             @RequestBody FieldWorkArea area,
                             HttpServletRequest req) {
        SessionUtil.requireUser(req);
        area.setAreaId(areaId);
        areaService.update(area);
        return Result.ok();
    }

    /** 停用作业区 */
    @PostMapping("/{areaId}/deactivate")
    public Result<?> deactivate(@PathVariable Integer areaId, HttpServletRequest req) {
        SessionUtil.requireUser(req);
        areaService.deactivate(areaId);
        return Result.ok("作业区已停用");
    }

    /** 新增分区 */
    @PostMapping("/{areaId}/subarea")
    public Result<FieldSubArea> addSubArea(@PathVariable Integer areaId,
                                            @RequestBody FieldSubArea subArea,
                                            HttpServletRequest req) {
        SessionUtil.requireUser(req);
        subArea.setAreaId(areaId);
        FieldSubArea s = areaService.addSubArea(subArea);
        return Result.ok("分区已添加", s);
    }

    /** 作业区下所有分区 */
    @GetMapping("/{areaId}/subareas")
    public Result<List<FieldSubArea>> subAreas(@PathVariable Integer areaId,
                                                HttpServletRequest req) {
        SessionUtil.requireUser(req);
        return Result.ok(areaService.listSubAreas(areaId));
    }
}
