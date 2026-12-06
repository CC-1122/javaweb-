package com.senzhi.common.interceptor;

import com.senzhi.common.annotation.RequireRole;
import com.senzhi.common.result.BusinessException;
import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.SysUser;
import com.senzhi.entity.SysUserRole;
import com.senzhi.service.SysUserRoleService;
import com.senzhi.mapper.BizFileMapper;
import com.senzhi.mapper.CommunityPostMapper;
import com.senzhi.entity.BizFile;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * AuthInterceptor —— Spring MVC 拦截器
 * 在 Controller 方法执行前检查 @RequireRole 注解声明的角色权限
 */
public class AuthInterceptor implements HandlerInterceptor {

    @Autowired(required = false)
    private SysUserRoleService userRoleService;

    @Autowired(required = false)
    private BizFileMapper fileMapper;

    @Autowired(required = false)
    private CommunityPostMapper communityPostMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod)) return true;
        HandlerMethod hm = (HandlerMethod) handler;

        SysUser user = SessionUtil.getUser(request);
        if (user == null) {
            if (isPublicRequest(request)) return true;
            throw new BusinessException(401, "请先登录");
        }

        // 1) 先查方法，再查类
        RequireRole anno = hm.getMethodAnnotation(RequireRole.class);
        if (anno == null) {
            anno = hm.getBeanType().getAnnotation(RequireRole.class);
        }
        if (anno == null) return true; // 无注解=登录即可

        // 2) 查询用户角色（按角色码判断超级管理员，而不是用户名）
        List<String> userRoles = userRoleService != null
            ? userRoleService.getRoleCodesByUserId(user.getUserId())
            : java.util.Collections.<String>emptyList();

        if (userRoles.contains("SUPER_ADMIN")) return true;

        // 3) 检查用户是否拥有任意声明的角色
        for (String need : anno.value()) {
            if (userRoles.contains(need)) return true;
        }

        throw new BusinessException(403, "当前账号无权限执行此操作（需要角色: " + String.join(",", anno.value()) + "）");
    }

    private boolean isPublicRequest(HttpServletRequest request) {
        if (!"GET".equalsIgnoreCase(request.getMethod()) && !"HEAD".equalsIgnoreCase(request.getMethod())) {
            return false;
        }
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (path.startsWith("/api/species/") || path.startsWith("/api/taxon/")
                || path.startsWith("/api/knowledge/") || path.startsWith("/api/sample/by-species/")
                || "/api/community/post/list".equals(path) || "/api/expert/question/list".equals(path)) {
            return true;
        }
        if (path.matches("^/api/community/post/[0-9]+(?:/comments)?$")
                || path.matches("^/api/expert/question/[0-9]+$")) {
            return true;
        }
        if (path.matches("^/api/file/[0-9]+/content$") && fileMapper != null) {
            try {
                Integer id = Integer.valueOf(path.split("/")[3]);
                BizFile file = fileMapper.selectById(id);
                if (file != null && file.getStoredPath() != null && file.getStoredPath().startsWith("classpath:")) {
                    return true;
                }
                return communityPostMapper != null && communityPostMapper.countPublishedByImage(id) > 0;
            } catch (Exception e) {
                return false;
            }
        }
        return false;
    }
}
