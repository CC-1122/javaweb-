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
 *
 * <p>解决的问题：把所有入口（页面、AJAX、文件下载）的“是否已登录”判断前置到
 * 过滤器层，避免任何一个 Controller 忘写校验就形成未授权访问；同时兼顾
 * 浏览器请求（重定向到登录页）与接口请求（返回 JSON 401）两种响应形态。</p>
 *
 * <p>链路位置：WebSecurityFilter（响应头 + 跨站写防护）→ <b>AuthFilter</b>
 * → DispatcherServlet → AuthInterceptor（@RequireRole 角色校验）→ Controller。
 * 因为工作在 DispatcherServlet 之前，此时还没有 Handler 信息，只能按 URL 做粗粒度判断。</p>
 *
 * <p>配置来源：web.xml 中 filter 的初始化参数 excludeUrls（逗号分隔的路径前缀），
 * 以及通过 ServletContext 取到的 Spring 根容器 Bean（用户、角色、文件、社区 Mapper）。</p>
 *
 * 注意：本类未加 @Component，必须在 web.xml 中显式声明 &lt;filter&gt; 才会生效。
 *
 * @author 森知团队
 */
public class AuthFilter implements Filter {

    private Set<String> excludeUrls = new HashSet<String>();
    private SysUserService userService;
    private SysRoleMapper roleMapper;
    private BizFileMapper fileMapper;
    private CommunityPostMapper communityPostMapper;

    /**
     * 过滤器初始化（容器启动时调用一次）。
     *
     * <p>做两件事：① 读取 web.xml 的 excludeUrls 初始化参数并切成前缀集合；
     * ② 从 ServletContext 拿到 Spring 根容器，取出后续鉴权需要的 Bean。
     * 注意这里必须用 getRequiredWebApplicationContext——Filter 由容器创建，
     * 不受 Spring 管理，无法用 @Autowired 注入。</p>
     *
     * @param filterConfig 容器传入的过滤器配置，用于读取 init-param 与 ServletContext
     * @throws ServletException Spring 容器尚未就绪时抛出（配置错误应尽早暴露）
     */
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

    /**
     * 过滤主流程：静态资源直放 → 刷新登录态 → 白名单直放 → 未登录则拦截。
     *
     * <p>处理顺序（顺序即优先级，不可随意调整）：</p>
     * <ol>
     *   <li>静态资源（/static/、/media/、css/js/图片/字体/音频）直接放行；</li>
     *   <li>若 Session 里有用户，每次请求都回查数据库：账号被禁用或已删除则立即注销会话，
     *       否则刷新角色列表写回 Session —— 保证“禁用/降权”实时生效，不必等 Session 过期；</li>
     *   <li>excludeUrls 白名单与公开只读接口放行；</li>
     *   <li>仍未登录时：/api/** 或异步请求返回 JSON 401；普通页面请求 302 跳登录页。</li>
     * </ol>
     *
     * <p>拦截时直接 return、不再调用 chain.doFilter，请求链到此终止，不会进入 DispatcherServlet。</p>
     *
     * @param req   容器传入的请求（此处强转为 HttpServletRequest）
     * @param resp  容器传入的响应（此处强转为 HttpServletResponse）
     * @param chain 过滤器链，放行时调用其 doFilter 继续向下传递
     * @throws IOException     写 JSON 或重定向时的 IO 异常
     * @throws ServletException 下游处理抛出的 Servlet 异常
     */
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

    /**
     * 判断是否为“匿名可访问的公开只读请求”。
     *
     * <p>先要求方法是 GET/HEAD（写操作一律不放行），再按三类白名单匹配：
     * 首页与公开页面、公开只读 API 前缀、以及“内置素材文件内容”接口。
     * 用户上传的文件不在公开范围，必须登录并通过归属校验（见 isClasspathFile /
     * isPublishedCommunityImage）。</p>
     *
     * @param request 当前请求，用于判断 HTTP method
     * @param path    去掉 contextPath 后的请求路径
     * @return true 表示无需登录即可访问
     */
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

    /**
     * 判断该文件是否已被某条已发布的社区帖子引用为配图。
     *
     * <p>用于放行“公示性”图片：社区帖子本身是公开内容，其配图也应无需登录可看。</p>
     *
     * @param path 形如 /api/file/{id}/content 的请求路径
     * @return true 表示有已发布帖子引用该图片
     */
    private boolean isPublishedCommunityImage(String path) {
        try {
            Integer fileId = Integer.valueOf(path.split("/")[3]);
            return communityPostMapper.countPublishedByImage(fileId) > 0;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 判断文件是否属于随应用打包的内置素材（stored_path 以 classpath: 开头）。
     *
     * <p>内置素材是产品自带的演示资源，公开可看；用户上传的文件走磁盘存储，不在此列。</p>
     *
     * @param path 形如 /api/file/{id}/content 的请求路径
     * @return true 表示是 classpath 内置素材
     */
    private boolean isClasspathFile(String path) {
        try {
            Integer fileId = Integer.valueOf(path.split("/")[3]);
            com.senzhi.entity.BizFile file = fileMapper.selectById(fileId);
            return file != null && file.getStoredPath() != null && file.getStoredPath().startsWith("classpath:");
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 前缀匹配 web.xml 配置的 excludeUrls（如登录、注册、验证码、静态资源映射）。
     *
     * @param path 去掉 contextPath 后的请求路径
     * @return true 表示命中白名单前缀，直接放行
     */
    private boolean isExcluded(String path) {
        for (String ex : excludeUrls) {
            String key = ex.trim();
            if (!key.isEmpty() && path.startsWith(key)) return true;
        }
        return false;
    }

    /**
     * 判断是否为前端静态资源（可匿名加载）。
     *
     * <p>注意 /api/ 开头一律不算静态资源，防止绕过鉴权；
     * 用户上传目录也不再作为静态资源放行。</p>
     *
     * @param path 去掉 contextPath 后的请求路径
     * @return true 表示静态资源，无需登录
     */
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
    /**
     * 判断调用方期望的响应体类型（用于决定未登录时返回 JSON 还是跳登录页）。
     *
     * <p>判定依据依次为：路径以 /api/ 开头、X-Requested-With: XMLHttpRequest、
     * Accept 头包含 application/json。任一命中即视为接口请求。</p>
     *
     * @param req  当前请求，用于读取请求头
     * @param path 去掉 contextPath 后的请求路径
     * @return true 表示应返回 JSON
     */
    private boolean isJsonRequest(HttpServletRequest req, String path) {
        if (path.startsWith("/api/")) return true;
        String xhr = req.getHeader("X-Requested-With");
        if ("XMLHttpRequest".equals(xhr)) return true;
        String accept = req.getHeader("Accept");
        return accept != null && accept.contains("application/json");
    }

    /**
     * 直接写出统一格式的 JSON 响应体（code/msg/data）。
     *
     * <p>HTTP 状态码固定 200，业务错误码放在响应体的 code 字段，
     * 与 Result 的约定保持一致，便于前端统一拦截处理。</p>
     *
     * @param response 响应对象
     * @param code     业务码（401 未登录等）
     * @param msg      提示文案，会直接拼进 JSON，禁止包含未转义的双引号
     * @throws IOException 输出流写入失败
     */
    private void writeJson(HttpServletResponse response, int code, String msg) throws IOException {
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType("application/json;charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(
                "{\"code\":" + code + ",\"msg\":\"" + msg + "\",\"data\":null}");
    }

    /**
     * 过滤器销毁回调。本过滤器未持有需要释放的资源，留空实现即可。
     *
     * <p>容器关闭或应用重新部署时调用。</p>
     */
    @Override
    public void destroy() { }
}
