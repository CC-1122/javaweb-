package com.senzhi.common.interceptor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * LogInterceptor —— 记录每个 Controller 请求耗时、URI、参数量
 * 详细操作日志由 AOP 切面 OperationLogAspect 写入 sys_operation_log
 */
public class LogInterceptor implements HandlerInterceptor {
    private static final Logger log = LoggerFactory.getLogger("ACCESS");

    private static final String START_KEY = "_LOG_START";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        request.setAttribute(START_KEY, System.currentTimeMillis());
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        long start = (long) request.getAttribute(START_KEY);
        long cost  = System.currentTimeMillis() - start;

        String handlerName = handler instanceof HandlerMethod
            ? ((HandlerMethod) handler).getBeanType().getSimpleName() + "#" + ((HandlerMethod) handler).getMethod().getName()
            : handler.toString();

        log.info("{} {} -> {} cost={}ms status={}",
            request.getMethod(), request.getRequestURI(),
            handlerName, cost, response.getStatus());
    }
}
