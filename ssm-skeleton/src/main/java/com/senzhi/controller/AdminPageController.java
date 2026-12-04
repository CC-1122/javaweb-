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

/** 管理端页面路由：账号管理 */
@Controller
@RequestMapping("/page/admin")
public class AdminPageController {

    @Autowired private SysUserRoleService userRoleService;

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

    @GetMapping("/content")
    public String contentAdmin(HttpServletRequest req) {
        return hasAdminRole(req) ? "admin/content" : "error/403";
    }

    @GetMapping("/expert")
    public String expertAdmin(HttpServletRequest req) {
        return hasAdminRole(req) ? "admin/expert" : "error/403";
    }

    private boolean hasAdminRole(HttpServletRequest req) {
        SysUser user = SessionUtil.getUser(req);
        if (user == null) return false;
        List<String> roles = userRoleService.getRoleCodesByUserId(user.getUserId());
        return roles != null && (roles.contains("ADMIN") || roles.contains("SUPER_ADMIN"));
    }
}
