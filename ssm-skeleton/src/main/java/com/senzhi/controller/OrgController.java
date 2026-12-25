package com.senzhi.controller;

import com.github.pagehelper.PageInfo;
import com.senzhi.common.annotation.RequireRole;
import com.senzhi.common.result.Result;
import com.senzhi.common.web.BaseController;
import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.FieldProject;
import com.senzhi.entity.OrgMember;
import com.senzhi.entity.OrgOrganization;
import com.senzhi.entity.SysUser;
import com.senzhi.service.OrgService;
import com.senzhi.service.SysUserService;
import com.senzhi.common.result.BusinessException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * 单位与项目控制器 —— 管理部门/单位（org_organization）、单位成员（org_member）和野外项目（field_project）。
 * <p>调用链：管理端单位管理、项目配置页面 → 本类 → OrgService / SysUserService → org_organization、org_member、field_project、sys_user 等表。</p>
 * <p>权限：查询接口（单位列表、成员列表、项目列表）只要求已登录，数据范围由 Service 按当前用户身份过滤；
 * 新增单位、启用/停用单位需要 ADMIN 或 SUPER_ADMIN；添加/移除成员、创建项目需要 ORG_MGR、ADMIN 或 SUPER_ADMIN。
 * 游客无法访问任何接口。</p>
 * <p>作者：森知团队</p>
 */
/** 单位 / 项目 Controller */
@RestController
@RequestMapping("/api/org")
public class OrgController extends BaseController {

    @Autowired private OrgService orgService;
    @Autowired private SysUserService userService;

    // ============== 单位 CRUD ==============

    /**
     * POST /api/org 新建一个单位（如某自然保护区管理局）。
     * @param org 请求体里的单位信息（名称、类型、联系人、地址等）
     * @param req 当前请求，用于从 Session 取登录用户作为创建人
     * @return Result.data 为保存后的 OrgOrganization（含生成的 orgId）
     */
    /** 创建单位（ADMIN） */
    @PostMapping
    @RequireRole({"ADMIN", "SUPER_ADMIN"})
    public Result<OrgOrganization> createOrg(@RequestBody OrgOrganization org,
                                               HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        OrgOrganization o = orgService.createOrg(org, user.getUserId());
        return Result.ok("单位已创建", o);
    }

    /**
     * POST /api/org/{orgId}/status 启用或停用某个单位。
     * @param orgId 单位 ID（路径参数）
     * @param status 目标状态：1 启用，其他值视为停用
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为提示文案“单位已启用”或“单位已停用”
     */
    @PostMapping("/{orgId}/status")
    @RequireRole({"ADMIN", "SUPER_ADMIN"})
    public Result<?> changeOrgStatus(@PathVariable Integer orgId,
                                     @RequestParam Integer status,
                                     HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        orgService.changeOrgStatus(orgId, status, user.getUserId());
        return Result.ok(status == 1 ? "单位已启用" : "单位已停用");
    }

    /**
     * GET /api/org/list 分页查询当前用户可见的单位列表。
     * @param keyword 单位名称关键字，可选，模糊搜索
     * @param pageNum 页码，从 1 开始，默认 1
     * @param pageSize 每页条数，默认 10
     * @param req 当前请求，用于从 Session 取登录用户（Service 据此过滤数据范围）
     * @return Result.data 为 PageInfo，list 是 OrgOrganization 列表（单位名称、类型、状态、联系方式等）
     */
    /** 单位列表（支持 keyword + 分页） */
    @GetMapping("/list")
    public Result<PageInfo<OrgOrganization>> listOrgs(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        PageInfo<OrgOrganization> info = orgService.listOrgsForUser(keyword, pageNum, pageSize, user.getUserId());
        return Result.ok(info);
    }

    // ============== 单位成员 ==============

    /**
     * GET /api/org/{orgId}/members 列出某个单位的全部成员。
     * @param orgId 单位 ID（路径参数）
     * @param req 当前请求，用于从 Session 取登录用户（Service 校验是否有权查看该单位）
     * @return Result.data 为 List&lt;OrgMember&gt;，元素含成员记录 ID、用户信息、单位内职务等
     */
    /** 某单位的成员列表 */
    @GetMapping("/{orgId}/members")
    public Result<List<OrgMember>> members(@PathVariable Integer orgId,
                                            HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        return Result.ok(orgService.listMembersForUser(orgId, user.getUserId()));
    }

    /**
     * POST /api/org/{orgId}/member 往单位里添加一个成员（可用用户 ID 或登录账号指定人）。
     * @param orgId 单位 ID（路径参数）
     * @param userId 目标用户 ID，可选；与 username 至少给一个
     * @param username 目标用户的登录账号，可选；userId 为空时才按账号查人
     * @param duty 该成员在单位内的职务/岗位说明，可选
     * @param req 当前请求，用于从 Session 取登录用户作为操作人
     * @return Result.data 为新建的 OrgMember 记录
     * @throws BusinessException 400 既没给 userId 也没给 username；404 账号不存在
     */
    /** 添加单位成员 */
    @PostMapping("/{orgId}/member")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<OrgMember> addMember(@PathVariable Integer orgId,
                                         @RequestParam(required = false) Integer userId,
                                         @RequestParam(required = false) String username,
                                         @RequestParam(required = false) String duty,
                                         HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        Integer targetId = userId;
        if (targetId == null && username != null && !username.trim().isEmpty()) {
            SysUser target = userService.getByUsername(username.trim());
            if (target == null) throw new BusinessException(404, "账号不存在");
            targetId = target.getUserId();
        }
        if (targetId == null) throw new BusinessException(400, "请提供用户ID或账号");
        OrgMember m = orgService.addMember(orgId, targetId, duty, user.getUserId());
        return Result.ok("成员已添加", m);
    }

    /**
     * DELETE /api/org/member/{id} 把某个成员移出单位。
     * @param id 成员记录 ID（org_member 主键，注意不是用户 ID）
     * @param req 当前请求，用于从 Session 取登录用户作为操作人
     * @return Result.data 为空，仅表示移除成功
     */
    /** 移除成员（按成员记录 id） */
    @DeleteMapping("/member/{id}")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<?> removeMember(@PathVariable Integer id, HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        orgService.removeMember(id, user.getUserId());
        return Result.ok();
    }

    // ============== 项目 ==============

    /**
     * POST /api/org/project 新建一个野外项目（项目下再挂任务）。
     * @param project 请求体里的项目信息（名称、所属单位、起止时间、负责人等）
     * @param req 当前请求，用于从 Session 取登录用户作为创建人
     * @return Result.data 为保存后的 FieldProject（含生成的 projectId）
     */
    /** 创建项目 */
    @PostMapping("/project")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<FieldProject> createProject(@RequestBody FieldProject project,
                                               HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        FieldProject p = orgService.createProject(project, user.getUserId());
        return Result.ok("项目已创建", p);
    }

    /**
     * GET /api/org/project/list 分页查询当前用户可见的项目。
     * @param orgId 单位 ID，可选，只看某个单位的项目
     * @param pageNum 页码，从 1 开始，默认 1
     * @param pageSize 每页条数，默认 10
     * @param req 当前请求，用于从 Session 取登录用户
     * @return Result.data 为 PageInfo，list 是 FieldProject 列表（项目名称、单位、时间范围、状态等）
     */
    /** 项目列表 */
    @GetMapping("/project/list")
    public Result<PageInfo<FieldProject>> listProjects(
            @RequestParam(required = false) Integer orgId,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        PageInfo<FieldProject> info = orgService.listProjectsForUser(orgId, pageNum, pageSize, user.getUserId());
        return Result.ok(info);
    }
}
