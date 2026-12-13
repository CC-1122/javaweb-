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

/**
 * 作业区/分区控制器 —— 维护野外作业的区域（作业区 field_work_area）及其下属分区（field_sub_area）。
 * <p>调用链：作业区管理页面 → 本类 → AreaService → FieldWorkAreaMapper / FieldSubAreaMapper → field_work_area、field_sub_area 表。</p>
 * <p>权限：查询接口（list、detail、subareas）只要求已登录，数据范围由 Service 按当前用户所属组织过滤；
 * 写操作（新增/修改/停用作业区、新增/修改/停用分区）额外标注 @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})，
 * 即只有单位管理者、管理员、超级管理员可以改，游客与普通采集员只能看。</p>
 * <p>作者：森知团队</p>
 */
/** 作业区 / 分区 Controller（写操作限单位管理者及以上） */
@RestController
@RequestMapping("/api/area")
public class AreaController extends BaseController {

    @Autowired private AreaService areaService;

    /**
     * POST /api/area 新建一个作业区（如某片山林/湿地）。创建人自动取当前登录用户。
     * @param area 请求体里的作业区信息（名称、所属组织、中心经纬度、边界等），创建人字段以后端写入为准
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为保存后的 FieldWorkArea（含生成的 areaId）
     * @throws com.senzhi.common.result.BusinessException 参数不合法、名称重复等业务校验失败时抛出（由 Service 抛出）
     */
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

    /**
     * GET /api/area/list 分页查询当前用户可看的作业区。
     * @param orgId 组织 ID，可选，只看某个单位的作业区
     * @param keyword 名称关键字，可选，模糊搜索
     * @param pageNum 页码，从 1 开始，默认 1
     * @param pageSize 每页条数，默认 10
     * @param req 当前请求，用于从 Session 取登录用户（Service 据此做数据权限过滤）
     * @return Result.data 为 PageInfo，list 是 FieldWorkArea 列表（作业区编号、名称、所属组织、面积、中心坐标、状态等）
     */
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

    /**
     * GET /api/area/{areaId} 查看某个作业区的详情。
     * @param areaId 作业区 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为 FieldWorkArea 对象；无权查看或不存在时由 Service 抛业务异常
     */
    /** 作业区详情 */
    @GetMapping("/{areaId}")
    public Result<FieldWorkArea> detail(@PathVariable Integer areaId,
                                         HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return Result.ok(areaService.getForUser(areaId, user.getUserId()));
    }

    /**
     * PUT /api/area/{areaId} 修改作业区信息。
     * @param areaId 作业区 ID（路径参数），会回填到请求体对象上，避免前端漏传
     * @param area 请求体里的待更新字段（只更新非空字段）
     * @param req 当前请求，用于从 Session 取登录用户（记录修改人并做数据权限校验）
     * @return Result.data 为空，仅表示更新成功
     */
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

    /**
     * POST /api/area/{areaId}/deactivate 停用作业区（软停用，不物理删除，历史任务仍可追溯）。
     * @param areaId 作业区 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为提示文案“作业区已停用”
     */
    /** 停用作业区 */
    @PostMapping("/{areaId}/deactivate")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<?> deactivate(@PathVariable Integer areaId, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        areaService.deactivate(areaId, user.getUserId());
        return Result.ok("作业区已停用");
    }

    /**
     * POST /api/area/{areaId}/subarea 在指定作业区下新增一个分区。
     * @param areaId 所属作业区 ID（路径参数），会回填到请求体对象上
     * @param subArea 请求体里的分区信息（名称、边界坐标等）
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为保存后的 FieldSubArea（含生成的 subAreaId）
     */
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

    /**
     * PUT /api/area/subarea/{subAreaId} 修改分区信息。
     * @param subAreaId 分区 ID（路径参数），会回填到请求体对象上
     * @param subArea 请求体里的待更新字段
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为提示文案“分区已更新”
     */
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

    /**
     * POST /api/area/subarea/{subAreaId}/deactivate 停用分区。
     * @param subAreaId 分区 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为提示文案“分区已停用”
     */
    /** 停用分区 */
    @PostMapping("/subarea/{subAreaId}/deactivate")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<?> deactivateSubArea(@PathVariable Integer subAreaId,
                                       HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        areaService.deactivateSubArea(subAreaId, user.getUserId());
        return Result.ok("分区已停用");
    }

    /**
     * GET /api/area/{areaId}/subareas 列出某个作业区下的全部分区。
     * @param areaId 作业区 ID（路径参数）；方法内先调 getForUser 做一次权限校验，再查分区
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为 List&lt;FieldSubArea&gt;，元素含分区 ID、名称、边界坐标等
     */
    /** 作业区下所有分区 */
    @GetMapping("/{areaId}/subareas")
    public Result<List<FieldSubArea>> subAreas(@PathVariable Integer areaId,
                                                HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        areaService.getForUser(areaId, user.getUserId());
        return Result.ok(areaService.listSubAreas(areaId));
    }
}
