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
 *
 * <p>解决的问题：出问题时需要快速定位“哪个接口慢、是否 200、走到哪个 Controller”，
 * 这类访问日志属于横切关注点，不适合写进业务代码；本拦截器只做轻量埋点，
 * 不落库、不做业务判断。</p>
 *
 * <p>链路位置：DispatcherServlet 内部，紧随 AuthInterceptor 之后
 * → <b>LogInterceptor#preHandle</b>（打开始时间戳）→ Controller
 * → <b>#afterCompletion</b>（算耗时并输出 ACCESS 日志）。
 * 与 OperationLogAspect 的分工：本类记录“访问层”信息（不落库），
 * 切面记录“业务操作”信息（写 sys_operation_log）。</p>
 *
 * <p>配置来源：spring-mvc.xml 的 &lt;mvc:interceptors&gt; 注册；未注册则不生效。</p>
 *
 * <p>preHandle 返回值语义：恒返回 true（只埋点，不阻断请求）；
 * 若返回 false 则 Controller 不会执行。afterCompletion 在视图渲染完成后调用，
 * 即使 Controller 抛异常也会执行，因此耗时统计覆盖完整链路。</p>
 *
 * @author 森知团队
 */
public class LogInterceptor implements HandlerInterceptor {
    private static final Logger log = LoggerFactory.getLogger("ACCESS");

    private static final String START_KEY = "_LOG_START";

    /**
     * 请求进入 Controller 前打时间戳，存入 request 作用域供 afterCompletion 取用。
     *
     * @param request  当前请求，作为存放开始时间的载体
     * @param response 当前响应（本方法不使用）
     * @param handler  即将执行的处理器
     * @return 恒为 true，不阻断任何请求
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        request.setAttribute(START_KEY, System.currentTimeMillis());
        return true;
    }

    /**
     * 请求处理完成后（视图渲染结束）计算耗时并输出一条 ACCESS 日志。
     *
     * <p>日志格式：METHOD URI -> Controller#方法 cost=xxms status=HTTP状态码。
     * 这里是观察接口性能与错误率的最低成本手段。</p>
     *
     * @param request  当前请求，取出 preHandle 存入的开始时间
     * @param response 当前响应，读取最终 HTTP 状态码
     * @param handler  已执行的处理器；是 HandlerMethod 时打印“类名#方法名”，否则打印 toString
     * @param ex       Controller 抛出的异常（本方法不处理，仅记录在日志中由状态码体现）
     */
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
