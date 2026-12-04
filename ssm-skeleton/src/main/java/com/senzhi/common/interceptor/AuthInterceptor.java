package com.senzhi.common.interceptor;

import com.senzhi.common.annotation.RequireRole;
import com.senzhi.common.result.BusinessException;
import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.SysRole;
import com.senzhi.entity.SysUser;
import com.senzhi.service.SysUserRoleService;
import com.senzhi.service.SysUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * AuthInterceptor —— Spring MVC 拦截器
 * 在 Controller 方法执行前检查 @RequireRole 注解声明的角色权限
 */
public class AuthInterceptor implements HandlerInterceptor {

    @Autowired(required = false)
    private SysUserRoleService userRoleService;
    @Autowired(required = false)
    private SysUserService userService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws IOException {
        if (!(handler instanceof HandlerMethod)) return true;
        HandlerMethod hm = (HandlerMethod) handler;

        SysUser user = SessionUtil.getUser(request);
        String uri = request.getRequestURI().replaceFirst(request.getContextPath(), "");
        if (user == null && isPublicRead(request, uri)) {
            return true;
        }
        if (user == null) {
            throw new BusinessException(401, "请先登录");
        }

        List<String> userRoles = freshRoles(request, user);
        String blocked = blockedByRole(uri, userRoles);
        if (blocked != null) {
            return deny(request, response, blocked);
        }

        RequireRole anno = hm.getMethodAnnotation(RequireRole.class);
        if (anno == null) {
            anno = hm.getBeanType().getAnnotation(RequireRole.class);
        }
        if (anno == null) return true;

        if (userRoles.contains("SUPER_ADMIN")) return true;

        for (String need : anno.value()) {
            if (userRoles.contains(need)) return true;
        }
        return deny(request, response, "当前账号无权限执行此操作");
    }

    private List<String> freshRoles(HttpServletRequest request, SysUser user) {
        if (userService == null) return new ArrayList<String>();
        SysUser fresh = userService.getById(user.getUserId());
        if (fresh == null || fresh.getStatus() == null || fresh.getStatus() != 1) {
            SessionUtil.logout(request.getSession(false));
            throw new BusinessException(403, "账号已被禁用");
        }
        user.setStatus(fresh.getStatus());
        user.setRealName(fresh.getRealName());
        List<String> codes = userService.getRoleCodesByUserId(user.getUserId());
        List<SysRole> roleList = new ArrayList<SysRole>();
        for (String code : codes) {
            SysRole role = new SysRole();
            role.setRoleCode(code);
            roleList.add(role);
        }
        user.setRoles(roleList);
        SessionUtil.putUser(request.getSession(false), user);
        return codes;
    }

    private boolean isPublicRead(HttpServletRequest request, String uri) {
        if (!"GET".equalsIgnoreCase(request.getMethod())) return false;
        if (uri.startsWith("/api/home/")) return true;
        if (uri.startsWith("/page/community/list") || uri.startsWith("/page/community/detail")) return true;
        if (uri.startsWith("/page/species/")) return true;
        if (uri.startsWith("/page/expert/question")) return true;
        if ("/api/community/post/list".equals(uri)) return true;
        if (uri.matches("/api/community/post/\\d+") || uri.matches("/api/community/post/\\d+/comments")) return true;
        if ("/api/species/list".equals(uri) || uri.matches("/api/species/\\d+")) return true;
        if (uri.startsWith("/api/taxon/")) return true;
        if ("/api/expert/question/list".equals(uri) || uri.matches("/api/expert/question/\\d+")) return true;
        return false;
    }

    private String blockedByRole(String uri, List<String> roles) {
        if (has(roles, "SUPER_ADMIN")) return null;
        if (uri.startsWith("/page/overview") || uri.startsWith("/api/overview")) {
            return has(roles, "ADMIN") ? null : "仅系统管理员可进入概览";
        }
        if (uri.startsWith("/page/expert/workbench") || uri.startsWith("/api/expert/verification")) {
            return has(roles, "EXPERT", "ADMIN") ? null : "仅专家或管理员可进入专家工作台";
        }
        if (uri.startsWith("/page/org") || uri.startsWith("/api/org") || uri.startsWith("/page/area") || uri.startsWith("/api/area")) {
            return has(roles, "ORG_MGR", "ADMIN") ? null : "仅单位管理者或管理员可管理单位与作业区";
        }
        if (uri.startsWith("/page/task") || uri.startsWith("/api/task")) {
            return has(roles, "WORKER", "ORG_MGR", "ADMIN") ? null : "仅作业人员、单位管理者或管理员可进入野外任务";
        }
        return null;
    }

    private boolean has(List<String> roles, String... need) {
        for (String code : need) {
            if (roles.contains(code)) return true;
        }
        return false;
    }

    private boolean deny(HttpServletRequest request, HttpServletResponse response, String msg) throws IOException {
        String uri = request.getRequestURI();
        if (uri.contains("/page/")) {
            response.sendRedirect(request.getContextPath() + "/page/error/403");
            return false;
        }
        throw new BusinessException(403, msg);
    }
}
