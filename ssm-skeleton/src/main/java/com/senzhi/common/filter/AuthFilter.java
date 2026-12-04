package com.senzhi.common.filter;

import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.SysUser;

import javax.servlet.*;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * AuthFilter —— Servlet 级过滤器（登录态强制校验 + 会话防盗链）
 * web.xml 中 url-pattern = /* ，excludeUrls 配置放行路径
 *
 * 与 Spring MVC 的 AuthInterceptor 职责划分：
 *   Filter  : 拦截一切请求，检查 Session 是否过期/丢失
 *   Interceptor : 进入 Controller 前做角色/接口粒度的权限控制
 */
public class AuthFilter implements Filter {

    private Set<String> excludeUrls = new HashSet<>();

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        String conf = filterConfig.getInitParameter("excludeUrls");
        if (conf != null) {
            String[] parts = conf.split(",");
            this.excludeUrls.addAll(Arrays.asList(parts));
        }
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest  request  = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) resp;
        String path = request.getRequestURI().replaceFirst(request.getContextPath(), "");

        // 1) 放行排除路径
        if (isExcluded(path)) {
            chain.doFilter(req, resp);
            return;
        }

        // 2) 放行静态资源
        if (isStatic(path)) {
            chain.doFilter(req, resp);
            return;
        }

        // 3) 游客可读：首页、已发布科普与社区
        if ("GET".equalsIgnoreCase(request.getMethod()) && isPublicRead(path)) {
            chain.doFilter(req, resp);
            return;
        }

        // 4) 鉴权
        HttpSession session = request.getSession(false);
        SysUser user = SessionUtil.getUser(session);

        if (user == null) {
            if (isAjax(request)) {
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"code\":401,\"msg\":\"登录已过期，请重新登录\",\"data\":null}");
            } else {
                response.sendRedirect(request.getContextPath() + "/page/login");
            }
            return;
        }

        // 4) 用户被禁用
        if (user.getStatus() != 1) {
            SessionUtil.logout(session);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":403,\"msg\":\"账号已被禁用\",\"data\":null}");
            return;
        }

        chain.doFilter(req, resp);
    }

    private boolean isPublicRead(String path) {
        if ("/".equals(path) || "/index.jsp".equals(path)) return true;
        if (path.startsWith("/api/home/")) return true;
        if (path.startsWith("/page/community/list") || path.startsWith("/page/community/detail")) return true;
        if (path.startsWith("/page/species/")) return true;
        if (path.startsWith("/page/expert/question")) return true;
        if ("/api/community/post/list".equals(path)) return true;
        if (path.matches("/api/community/post/\\d+") || path.matches("/api/community/post/\\d+/comments")) return true;
        if ("/api/species/list".equals(path) || path.matches("/api/species/\\d+")) return true;
        if (path.startsWith("/api/taxon/")) return true;
        if ("/api/expert/question/list".equals(path) || path.matches("/api/expert/question/\\d+")) return true;
        return false;
    }

    private boolean isExcluded(String path) {
        for (String ex : excludeUrls) {
            if (path.startsWith(ex.trim())) return true;
        }
        return false;
    }
    private boolean isStatic(String path) {
        return path.endsWith(".css") || path.endsWith(".js")
            || path.endsWith(".png") || path.endsWith(".jpg") || path.endsWith(".gif")
            || path.endsWith(".svg") || path.endsWith(".woff") || path.endsWith(".woff2");
    }
    private boolean isAjax(HttpServletRequest req) {
        String xhr = req.getHeader("X-Requested-With");
        String accept = req.getHeader("Accept");
        return "XMLHttpRequest".equals(xhr)
            || (accept != null && accept.contains("application/json"));
    }

    @Override
    public void destroy() {}
}
