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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

/** 单位 / 项目 Controller */
@RestController
@RequestMapping("/api/org")
public class OrgController extends BaseController {

    @Autowired private OrgService orgService;

    // ============== 单位 CRUD ==============

    /** 创建单位（ADMIN） */
    @PostMapping
    @RequireRole({"ADMIN", "SUPER_ADMIN"})
    public Result<OrgOrganization> createOrg(@RequestBody OrgOrganization org,
                                               HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        OrgOrganization o = orgService.createOrg(org, user.getUserId());
        return Result.ok("单位已创建", o);
    }

    /** 单位列表（支持 keyword + 分页） */
    @GetMapping("/list")
    public Result<PageInfo<OrgOrganization>> listOrgs(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            HttpServletRequest req) {
        SessionUtil.requireUser(req);
        PageInfo<OrgOrganization> info = orgService.listOrgs(keyword, pageNum, pageSize);
        return Result.ok(info);
    }

    // ============== 单位成员 ==============

    /** 某单位的成员列表 */
    @GetMapping("/{orgId}/members")
    public Result<List<OrgMember>> members(@PathVariable Integer orgId,
                                            HttpServletRequest req) {
        SessionUtil.requireUser(req);
        return Result.ok(orgService.listMembers(orgId));
    }

    /** 添加单位成员 */
    @PostMapping("/{orgId}/member")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<OrgMember> addMember(@PathVariable Integer orgId,
                                         @RequestParam Integer userId,
                                         @RequestParam(required = false) String duty,
                                         HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        OrgMember m = orgService.addMember(orgId, userId, duty, user.getUserId());
        return Result.ok("成员已添加", m);
    }

    /** 移除成员（按成员记录 id） */
    @DeleteMapping("/member/{id}")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<?> removeMember(@PathVariable Integer id, HttpServletRequest req) {
        SessionUtil.requireUser(req);
        orgService.removeMember(id);
        return Result.ok();
    }

    // ============== 项目 ==============

    /** 创建项目 */
    @PostMapping("/project")
    @RequireRole({"ORG_MGR", "ADMIN", "SUPER_ADMIN"})
    public Result<FieldProject> createProject(@RequestBody FieldProject project,
                                               HttpServletRequest req) {
        SysUser user = SessionUtil.requireUser(req);
        FieldProject p = orgService.createProject(project, user.getUserId());
        return Result.ok("项目已创建", p);
    }

    /** 项目列表 */
    @GetMapping("/project/list")
    public Result<PageInfo<FieldProject>> listProjects(
            @RequestParam(required = false) Integer orgId,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            HttpServletRequest req) {
        SessionUtil.requireUser(req);
        PageInfo<FieldProject> info = orgService.listProjects(orgId, pageNum, pageSize);
        return Result.ok(info);
    }
}
