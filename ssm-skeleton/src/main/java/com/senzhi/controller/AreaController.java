package com.senzhi.controller;

import com.github.pagehelper.PageInfo;
import com.senzhi.common.annotation.RequireRole;
import com.senzhi.common.result.Result;
import com.senzhi.common.web.BaseController;
import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.FieldSubArea;
import com.senzhi.entity.FieldWorkArea;
import com.senzhi.entity.SysUser;
import com.senzhi.service.AreaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

/** 作业区 / 分区 Controller（写操作限单位管理者及以上） */
@RestController
@RequestMapping("/api/area")
public class AreaController extends BaseController {

    @Autowired private AreaService areaService;

    /** 创建作业区 */
    @PostMapping
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<FieldWorkArea> create(@RequestBody FieldWorkArea area,
                                         HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        area.setCreatorId(user.getUserId());
        FieldWorkArea a = areaService.create(area, user.getUserId());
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
        SysUser user = SessionUtil.requireUser(req);
        PageInfo<FieldWorkArea> info = areaService.listForUser(orgId, keyword, pageNum, pageSize, user.getUserId());
        return Result.ok(info);
    }

    /** 作业区详情 */
    @GetMapping("/{areaId}")
    public Result<FieldWorkArea> detail(@PathVariable Integer areaId,
                                         HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return Result.ok(areaService.getForUser(areaId, user.getUserId()));
    }

    /** 更新作业区 */
    @PutMapping("/{areaId}")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<?> update(@PathVariable Integer areaId,
                             @RequestBody FieldWorkArea area,
                             HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        area.setAreaId(areaId);
        areaService.update(area, user.getUserId());
        return Result.ok();
    }

    /** 停用作业区 */
    @PostMapping("/{areaId}/deactivate")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<?> deactivate(@PathVariable Integer areaId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        areaService.deactivate(areaId, user.getUserId());
        return Result.ok("作业区已停用");
    }

    /** 新增分区 */
    @PostMapping("/{areaId}/subarea")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<FieldSubArea> addSubArea(@PathVariable Integer areaId,
                                            @RequestBody FieldSubArea subArea,
                                            HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        subArea.setAreaId(areaId);
        FieldSubArea s = areaService.addSubArea(subArea, user.getUserId());
        return Result.ok("分区已添加", s);
    }

    /** 修改分区 */
    @PutMapping("/subarea/{subAreaId}")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<?> updateSubArea(@PathVariable Integer subAreaId,
                                   @RequestBody FieldSubArea subArea,
                                   HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        subArea.setSubAreaId(subAreaId);
        areaService.updateSubArea(subArea, user.getUserId());
        return Result.ok("分区已更新");
    }

    /** 停用分区 */
    @PostMapping("/subarea/{subAreaId}/deactivate")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<?> deactivateSubArea(@PathVariable Integer subAreaId,
                                       HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        areaService.deactivateSubArea(subAreaId, user.getUserId());
        return Result.ok("分区已停用");
    }

    /** 作业区下所有分区 */
    @GetMapping("/{areaId}/subareas")
    public Result<List<FieldSubArea>> subAreas(@PathVariable Integer areaId,
                                                HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        areaService.getForUser(areaId, user.getUserId());
        return Result.ok(areaService.listSubAreas(areaId));
    }
}
