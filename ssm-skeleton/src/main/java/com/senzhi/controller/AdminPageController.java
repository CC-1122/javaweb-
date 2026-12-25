package com.senzhi.controller;

import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.SysUser;
import com.senzhi.service.SysUserRoleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * 管理端页面路由控制器 —— 把管理后台的几个页面（用户、文件、日志、内容、专家）渲染出来。
 * <p>调用链：浏览器地址栏 / 后台菜单 → 本类（只做登录态与角色判断）→ Thymeleaf 视图（admin/xxx 或 error/403），不查询业务数据。</p>
 * <p>权限：所有接口都必须已登录，并且当前用户拥有 ADMIN 或 SUPER_ADMIN 角色，否则直接返回 error/403 视图；游客无法访问任何管理页面。</p>
 * <p>作者：森知团队</p>
 */
/** 管理端页面路由：账号管理 */
@Controller
@RequestMapping("/page/admin")
public class AdminPageController {

    @Autowired private SysUserRoleService userRoleService;

    /**
     * GET /page/admin/user 打开用户管理页面。
     * @param req 当前 HTTP 请求，用于从 Session 中取出登录用户
     * @return 视图名：有权限返回 "admin/user"，未登录或无 ADMIN/SUPER_ADMIN 角色返回 "error/403"
     */
    @GetMapping("/user")
    public String userList(HttpServletRequest req) {
        SysUser user = SessionUtil.getUser(req);
        if (user == null) return "error/403";
        List<String> roles = userRoleService.getRoleCodesByUserId(user.getUserId());
        if (roles == null || (!roles.contains("ADMIN") && !roles.contains("SUPER_ADMIN"))) {
            return "error/403";
        }
        return "admin/user";
    }

    /**
     * GET /page/admin/file 打开文件管理页面。
     * @param req 当前 HTTP 请求，用于从 Session 中取出登录用户
     * @return 视图名：有权限返回 "admin/file"，未登录或无管理员角色返回 "error/403"
     */
    /** 文件管理页 */
    @GetMapping("/file")
    public String fileList(HttpServletRequest req) {
        SysUser user = SessionUtil.getUser(req);
        if (user == null) return "error/403";
        List<String> roles = userRoleService.getRoleCodesByUserId(user.getUserId());
        if (roles == null || (!roles.contains("ADMIN") && !roles.contains("SUPER_ADMIN"))) {
            return "error/403";
        }
        return "admin/file";
    }

    /**
     * GET /page/admin/log 打开操作日志页面。
     * @param req 当前 HTTP 请求，用于从 Session 中取出登录用户
     * @return 视图名：有权限返回 "admin/log"，未登录或无管理员角色返回 "error/403"
     */
    /** 操作日志页 */
    @GetMapping("/log")
    public String logList(HttpServletRequest req) {
        SysUser user = SessionUtil.getUser(req);
        if (user == null) return "error/403";
        List<String> roles = userRoleService.getRoleCodesByUserId(user.getUserId());
        if (roles == null || (!roles.contains("ADMIN") && !roles.contains("SUPER_ADMIN"))) {
            return "error/403";
        }
        return "admin/log";
    }

    /**
     * GET /page/admin/content 打开内容（知识库/物种资料）管理页面。
     * @param req 当前 HTTP 请求，用于从 Session 中取出登录用户
     * @return 视图名：有管理员角色返回 "admin/content"，否则返回 "error/403"
     */
    @GetMapping("/content")
    public String contentAdmin(HttpServletRequest req) {
        return hasAdminRole(req) ? "admin/content" : "error/403";
    }

    /**
     * GET /page/admin/expert 打开专家审核/管理页面。
     * @param req 当前 HTTP 请求，用于从 Session 中取出登录用户
     * @return 视图名：有管理员角色返回 "admin/expert"，否则返回 "error/403"
     */
    @GetMapping("/expert")
    public String expertAdmin(HttpServletRequest req) {
        return hasAdminRole(req) ? "admin/expert" : "error/403";
    }

    /** 私有辅助：未登录返回 false，已登录则判断角色码里是否含 ADMIN 或 SUPER_ADMIN。 */
    private boolean hasAdminRole(HttpServletRequest req) {
        SysUser user = SessionUtil.getUser(req);
        if (user == null) return false;
        List<String> roles = userRoleService.getRoleCodesByUserId(user.getUserId());
        return roles != null && (roles.contains("ADMIN") || roles.contains("SUPER_ADMIN"));
    }
}
