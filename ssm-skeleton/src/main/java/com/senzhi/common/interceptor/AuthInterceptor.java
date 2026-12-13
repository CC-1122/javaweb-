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
 *
 * <p>解决的问题：AuthFilter 只能按 URL 粗粒度判断“有没有登录”，
 * 无法知道即将执行的是哪个方法、带什么注解。本拦截器工作在 DispatcherServlet
 * 内部，此时 handler 已解析为 HandlerMethod，可以精确读取方法/类上的
 * {@link RequireRole} 完成接口级、角色级的细粒度鉴权。</p>
 *
 * <p>链路位置：WebSecurityFilter → AuthFilter → DispatcherServlet
 * → <b>AuthInterceptor#preHandle</b> → Controller 方法。
 * 本拦截器通常与 LogInterceptor 一起在 spring-mvc.xml 的 &lt;mvc:interceptors&gt; 中注册，
 * 顺序上建议排在 LogInterceptor 之后，以便耗时统计覆盖鉴权过程。</p>
 *
 * <p>preHandle 返回值语义：返回 true 继续执行后续拦截器与 Controller；
 * 返回 false 会中断请求（此处不返回 false，而是直接抛 BusinessException，
 * 交给 GlobalExceptionHandler 统一转成 Result JSON）。</p>
 *
 * <p>权限判定顺序：取方法上的注解 → 取类上的注解 → 都没有则“登录即可”。
 * 角色码 SUPER_ADMIN 视为超级管理员直接放行；其余按注解 value() 做 OR 匹配。</p>
 *
 * @author 森知团队
 */
public class AuthInterceptor implements HandlerInterceptor {

    @Autowired(required = false)
    private SysUserRoleService userRoleService;

    @Autowired(required = false)
    private BizFileMapper fileMapper;

    @Autowired(required = false)
    private CommunityPostMapper communityPostMapper;

    /**
     * 进入 Controller 之前的角色鉴权。
     *
     * <p>流程：非 HandlerMethod（如静态资源）直接放行 → 取 Session 用户，
     * 匿名用户放行公开只读接口、否则抛 401 → 读 @RequireRole（先方法后类），
     * 无注解表示“登录即可” → 查询用户角色码，SUPER_ADMIN 直接放行 →
     * 否则遍历注解声明的角色做 OR 匹配，全部不命中抛 403。</p>
     *
     * @param request  当前请求，用于取 Session 用户与请求路径
     * @param response 当前响应（本方法不直接写响应，异常由全局异常处理器输出）
     * @param handler  即将执行的处理器，通常是 HandlerMethod
     * @return true 表示校验通过，继续执行 Controller；正常路径下始终返回 true，
     *         拒绝访问时通过抛异常中断，不会返回 false
     * @throws BusinessException 未登录抛 401；角色不匹配抛 403
     */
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

    /**
     * 判断当前请求是否属于“匿名也可读”的公开接口。
     *
     * <p>与 AuthFilter#isPublicRequest 保持同一套规则：仅 GET/HEAD，
     * 且路径落在物种、分类、知识图谱、社区/专家公开列表、内置素材文件等范围内。
     * 这里再判一次是因为拦截器可能被单独配置到某些路径上，不能假设 Filter 一定先跑过。</p>
     *
     * @param request 当前请求
     * @return true 表示匿名可访问，不需要登录即可进入 Controller
     */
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
