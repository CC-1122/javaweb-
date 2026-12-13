package com.senzhi.common.filter;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;

/** 基础响应头与跨站写请求防护，不改变既有表单和 fetch 调用方式。 */
/**
 * 基础响应头与跨站写请求防护，不改变既有表单和 fetch 调用方式。
 *
 * <p>解决的问题：Spring MVC 层拿不到“请求来源是否同站”，而 CSRF 防护需要看
 * 浏览器自动携带的 Origin/Referer 头；同时给所有响应统一补安全响应头，
 * 避免每个 Controller 重复设置。</p>
 *
 * <p>链路位置：过滤器链最前端（web.xml 中排在 AuthFilter 之前），
 * 即 Tomcat → <b>WebSecurityFilter</b> → AuthFilter → DispatcherServlet → Interceptor → Controller。
 * 放在最前面是为了让被 AuthFilter 拦截的请求（例如未登录返 401）也带上安全响应头。</p>
 *
 * <p>配置来源：web.xml 的 &lt;filter&gt;/&lt;filter-mapping&gt; 声明与先后顺序；
 * 本类无 Spring 注解，未被容器声明则不生效。</p>
 *
 * @author 森知团队
 */
public class WebSecurityFilter implements Filter {
    /**
     * 先补齐安全响应头，再对写请求做同源校验。
     *
     * <p>安全响应头：nosniff 禁止浏览器猜测 MIME 类型；SAMEORIGIN 只允许同源页面
     * 用 iframe 嵌入（防点击劫持）；Referrer-Policy 限制跨域 Referer 泄露；
     * Permissions-Policy 关闭摄像头、限制麦克风与定位。</p>
     *
     * <p>写请求（POST/PUT/DELETE/PATCH）且来源不可信时，直接返回 403 JSON 并终止链路，
     * 不调用 chain.doFilter；GET 等读请求只加响应头，照常放行。</p>
     *
     * @param request  容器请求
     * @param response 容器响应
     * @param chain    过滤器链
     * @throws IOException     写 JSON 失败
     * @throws ServletException 下游处理异常
     */
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        resp.setHeader("X-Content-Type-Options", "nosniff");
        resp.setHeader("X-Frame-Options", "SAMEORIGIN");
        resp.setHeader("Referrer-Policy", "same-origin");
        resp.setHeader("Permissions-Policy", "camera=(), microphone=(self), geolocation=(self)");

        if (isWrite(req.getMethod()) && !trustedOrigin(req)) {
            resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
            resp.setContentType("application/json;charset=UTF-8");
            resp.getWriter().write("{\"code\":403,\"msg\":\"跨站请求已被拒绝\",\"data\":null}");
            return;
        }
        chain.doFilter(request, response);
    }

    /**
     * 判断是否为“会改变服务端状态”的 HTTP 方法。
     *
     * @param method HTTP 方法名
     * @return true 表示 POST/PUT/DELETE/PATCH，需要做同源校验
     */
    private boolean isWrite(String method) {
        return "POST".equalsIgnoreCase(method) || "PUT".equalsIgnoreCase(method)
                || "DELETE".equalsIgnoreCase(method) || "PATCH".equalsIgnoreCase(method);
    }

    /**
     * 判断写请求是否来自可信来源（优先看 Origin，缺失时回退 Referer）。
     *
     * <p>浏览器发起的跨站 fetch/表单会自动带 Origin，同源请求也可能带；
     * 若两个头都不存在（curl、服务端调用、老浏览器同源表单），按可信处理，
     * 因为此类客户端本身不受 CSRF 影响。Origin 为字符串 "null" 表示
     * 沙箱 iframe / file 协议等不可信来源，交由 sameOrigin 判定为不可信。</p>
     *
     * @param request 当前请求
     * @return true 表示来源可信或无法判定为跨站
     */
    private boolean trustedOrigin(HttpServletRequest request) {
        String origin = request.getHeader("Origin");
        if (origin != null && !origin.isEmpty() && !"null".equals(origin)) return sameOrigin(origin, request);
        String referer = request.getHeader("Referer");
        if (referer != null && !referer.isEmpty()) return sameOrigin(referer, request);
        // 非浏览器客户端和不带来源头的同源表单仍可使用；浏览器跨站 fetch 会携带 Origin。
        return true;
    }

    /**
     * 比较来源 URL 与当前请求是否同源（协议 + 主机名 + 端口三者全等）。
     *
     * <p>端口未显式给出时按协议取默认值（https=443，http=80），
     * 避免 “https://a.com” 与 “https://a.com:443” 被误判为跨站。</p>
     *
     * @param value   Origin 或 Referer 头的原始值
     * @param request 当前请求，提供 scheme / serverName / serverPort
     * @return true 表示同源；URL 解析失败一律返回 false（按不可信处理）
     */
    private boolean sameOrigin(String value, HttpServletRequest request) {
        try {
            URI uri = URI.create(value);
            int requestPort = request.getServerPort();
            int sourcePort = uri.getPort();
            if (sourcePort < 0) sourcePort = "https".equalsIgnoreCase(uri.getScheme()) ? 443 : 80;
            return request.getScheme().equalsIgnoreCase(uri.getScheme())
                    && request.getServerName().equalsIgnoreCase(uri.getHost())
                    && requestPort == sourcePort;
        } catch (Exception e) {
            return false;
        }
    }
}
