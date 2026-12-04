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
public class WebSecurityFilter implements Filter {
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

    private boolean isWrite(String method) {
        return "POST".equalsIgnoreCase(method) || "PUT".equalsIgnoreCase(method)
                || "DELETE".equalsIgnoreCase(method) || "PATCH".equalsIgnoreCase(method);
    }

    private boolean trustedOrigin(HttpServletRequest request) {
        String origin = request.getHeader("Origin");
        if (origin != null && !origin.isEmpty() && !"null".equals(origin)) return sameOrigin(origin, request);
        String referer = request.getHeader("Referer");
        if (referer != null && !referer.isEmpty()) return sameOrigin(referer, request);
        // 非浏览器客户端和不带来源头的同源表单仍可使用；浏览器跨站 fetch 会携带 Origin。
        return true;
    }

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
