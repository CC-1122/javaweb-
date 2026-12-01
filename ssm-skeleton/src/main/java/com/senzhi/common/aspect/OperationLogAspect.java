package com.senzhi.common.aspect;

import com.senzhi.entity.SysUser;
import com.senzhi.common.web.SessionUtil;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.util.Arrays;

/**
 * AOP 切面：记录关键业务操作日志
 * 切点：com.senzhi.service..* 包下所有 Service 方法
 * 目的：落实任务书"通过 AOP 记录关键业务操作日志"的课程知识点
 */
@Aspect
@Component
public class OperationLogAspect {

    private static final Logger log = LoggerFactory.getLogger("OPERATION");

    // 切点：所有 Service 类的 public 方法
    @Pointcut("execution(public * com.senzhi.service..*Service.*(..))")
    public void servicePoint() {}

    @Around("servicePoint()")
    public Object around(ProceedingJoinPoint pjp) throws Throwable {
        long start = System.currentTimeMillis();
        String className = pjp.getTarget().getClass().getSimpleName();
        String method    = pjp.getSignature().getName();
        String args      = Arrays.toString(pjp.getArgs());

        HttpServletRequest req = null;
        SysUser user = null;
        try {
            ServletRequestAttributes attr = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attr != null) {
                req = attr.getRequest();
                user = SessionUtil.getUser(req);
            }
        } catch (Exception ignore) {}

        Object result;
        String status = "SUCCESS";
        String errMsg = null;
        try {
            result = pjp.proceed();
        } catch (Throwable e) {
            status  = "FAIL";
            errMsg  = e.getMessage();
            result  = null;
            throw e;
        } finally {
            long cost = System.currentTimeMillis() - start;
            log.info("[OP] user={}({}) class={} method={} cost={}ms status={} args={} err={}",
                user == null ? "ANON" : user.getUsername(),
                user == null ? "-"    : user.getUserId(),
                className, method, cost, status, args, errMsg);
        }
        return result;
    }
}
