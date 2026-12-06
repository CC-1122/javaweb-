package com.senzhi.common.filter;

import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.SysRole;
import com.senzhi.entity.SysUser;
import com.senzhi.mapper.SysRoleMapper;
import com.senzhi.mapper.BizFileMapper;
import com.senzhi.mapper.CommunityPostMapper;
import com.senzhi.service.SysUserService;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.context.support.WebApplicationContextUtils;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * AuthFilter —— Servlet 级过滤器（登录态强制校验）
 * web.xml 中 url-pattern = /* ，excludeUrls 配置放行路径
 *
 * 职责划分：
 *   Filter      : 拦截一切请求，检查 Session 是否过期/丢失
 *   Interceptor : 进入 Controller 前做角色/接口粒度的权限控制
 *
 * 说明：
 *   1) /api/** 一律返回 JSON，避免前端 fetch 拿到登录页 HTML 导致解析失败；
 *   2) /uploads/** 不再按“静态资源”放行，文件访问需登录（受控访问）。
 */
public class AuthFilter implements Filter {

    private Set<String> excludeUrls = new HashSet<String>();
    private SysUserService userService;
    private SysRoleMapper roleMapper;
    private BizFileMapper fileMapper;
    private CommunityPostMapper communityPostMapper;

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        String conf = filterConfig.getInitParameter("excludeUrls");
        if (conf != null) {
            String[] parts = conf.split(",");
            this.excludeUrls.addAll(Arrays.asList(parts));
        }
        WebApplicationContext context = WebApplicationContextUtils.getRequiredWebApplicationContext(
                filterConfig.getServletContext());
        this.userService = context.getBean(SysUserService.class);
        this.roleMapper = context.getBean(SysRoleMapper.class);
        this.fileMapper = context.getBean(BizFileMapper.class);
        this.communityPostMapper = context.getBean(CommunityPostMapper.class);
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest  request  = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) resp;
        String path = request.getRequestURI().substring(request.getContextPath().length());

        // 1) 静态资源只包含前端资产和内置演示素材，用户上传文件不走此分支。
        if (isStatic(path)) {
            chain.doFilter(req, resp);
            return;
        }

        HttpSession session = request.getSession(false);
        SysUser user = SessionUtil.getUser(session);

        // 每次请求重新读取账号状态和角色，禁用或降权后无需等待 Session 过期。
        if (user != null) {
            SysUser current = userService.getById(user.getUserId());
            if (current == null || current.getStatus() == null || current.getStatus() != 1) {
                SessionUtil.logout(session);
                session = null;
                user = null;
            } else {
                List<SysRole> roles = roleMapper.selectByUserId(current.getUserId());
                current.setRoles(roles);
                SessionUtil.putUser(session, current);
                user = current;
            }
        }

        // 2) 认证接口和明确的公开页面/公开只读接口。
        if (isExcluded(path) || isPublicRequest(request, path)) {
            chain.doFilter(req, resp);
            return;
        }

        // 3) 鉴权
        if (user == null) {
            if (isJsonRequest(request, path)) {
                writeJson(response, 401, "登录已过期，请重新登录");
            } else {
                response.sendRedirect(request.getContextPath() + "/page/login");
            }
            return;
        }

        chain.doFilter(req, resp);
    }

    private boolean isPublicRequest(HttpServletRequest request, String path) {
        if (!"GET".equalsIgnoreCase(request.getMethod()) && !"HEAD".equalsIgnoreCase(request.getMethod())) {
            return false;
        }
        if ("/".equals(path) || "/index.jsp".equals(path)
                || "/page/species/list".equals(path) || "/page/species/detail".equals(path)
                || "/page/community/list".equals(path) || "/page/community/detail".equals(path)
                || "/page/expert/question".equals(path) || "/page/expert/question/detail".equals(path)
                || "/page/knowledge/graph".equals(path)) {
            return true;
        }
        if (path.startsWith("/api/species/") || path.startsWith("/api/taxon/")
                || path.startsWith("/api/knowledge/") || path.startsWith("/api/sample/by-species/")) {
            return true;
        }
        if ("/api/community/post/list".equals(path) || "/api/expert/question/list".equals(path)) {
            return true;
        }
        if (path.matches("^/api/community/post/[0-9]+(?:/comments)?$")
                || path.matches("^/api/expert/question/[0-9]+$")) {
            return true;
        }
        // 仅内置素材可公开播放/预览；用户上传的文件仍需登录并通过归属校验。
        return path.matches("^/api/file/[0-9]+/content$")
                && (isClasspathFile(path) || isPublishedCommunityImage(path));
    }

    private boolean isPublishedCommunityImage(String path) {
        try {
            Integer fileId = Integer.valueOf(path.split("/")[3]);
            return communityPostMapper.countPublishedByImage(fileId) > 0;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isClasspathFile(String path) {
        try {
            Integer fileId = Integer.valueOf(path.split("/")[3]);
            com.senzhi.entity.BizFile file = fileMapper.selectById(fileId);
            return file != null && file.getStoredPath() != null && file.getStoredPath().startsWith("classpath:");
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isExcluded(String path) {
        for (String ex : excludeUrls) {
            String key = ex.trim();
            if (!key.isEmpty() && path.startsWith(key)) return true;
        }
        return false;
    }

    private boolean isStatic(String path) {
        if (path.startsWith("/api/")) return false;
        return path.startsWith("/static/") || path.startsWith("/media/")
            || path.endsWith(".css") || path.endsWith(".js")
            || path.endsWith(".png") || path.endsWith(".jpg") || path.endsWith(".jpeg")
            || path.endsWith(".gif") || path.endsWith(".svg") || path.endsWith(".ico")
            || path.endsWith(".woff") || path.endsWith(".woff2")
            || path.endsWith(".mp3") || path.endsWith(".wav") || path.endsWith(".ogg");
    }

    /** /api/** 或显式声明的异步请求，一律返回 JSON */
    private boolean isJsonRequest(HttpServletRequest req, String path) {
        if (path.startsWith("/api/")) return true;
        String xhr = req.getHeader("X-Requested-With");
        if ("XMLHttpRequest".equals(xhr)) return true;
        String accept = req.getHeader("Accept");
        return accept != null && accept.contains("application/json");
    }

    private void writeJson(HttpServletResponse response, int code, String msg) throws IOException {
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType("application/json;charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(
                "{\"code\":" + code + ",\"msg\":\"" + msg + "\",\"data\":null}");
    }

    @Override
    public void destroy() { }
}
