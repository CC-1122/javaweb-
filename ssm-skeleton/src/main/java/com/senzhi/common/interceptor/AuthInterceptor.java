package com.senzhi.common.interceptor;

import com.senzhi.common.annotation.RequireRole;
import com.senzhi.common.result.BusinessException;
import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.SysUser;
import com.senzhi.entity.SysUserRole;
import com.senzhi.service.SysUserRoleService;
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

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod)) return true;
        HandlerMethod hm = (HandlerMethod) handler;

        SysUser user = SessionUtil.getUser(request);
        if (user == null) {
            throw new BusinessException(401, "请先登录");
        }

        // 1) 先查方法，再查类
        RequireRole anno = hm.getMethodAnnotation(RequireRole.class);
        if (anno == null) {
            anno = hm.getBeanType().getAnnotation(RequireRole.class);
        }
        if (anno == null) return true; // 无注解=登录即可

        // 2) 超级管理员全过
        if ("SUPER_ADMIN".equals(user.getUsername())) return true; // 简化，实际查角色表

        // 3) 检查用户是否拥有任意声明的角色
        List<String> userRoles = userRoleService != null
            ? userRoleService.getRoleCodesByUserId(user.getUserId())
            : java.util.Collections.emptyList();

        for (String need : anno.value()) {
            if (userRoles.contains(need)) return true;
        }

        throw new BusinessException(403, "当前账号无权限执行此操作（需要角色: " + String.join(",", anno.value()) + "）");
    }
}
