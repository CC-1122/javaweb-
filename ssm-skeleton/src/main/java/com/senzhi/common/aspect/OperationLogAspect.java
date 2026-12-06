package com.senzhi.common.aspect;

import com.senzhi.common.web.SessionUtil;
import com.senzhi.entity.SysOperationLog;
import com.senzhi.entity.SysUser;
import com.senzhi.mapper.SysOperationLogMapper;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.Arrays;

/**
 * AOP 切面：记录关键业务操作日志（任务书 8(2)）。
 * 切点：com.senzhi.service..*Service 的 public 方法；
 * 只落库“写操作”类方法，避免查询把日志表刷爆。
 */
@Aspect
@Component
public class OperationLogAspect {

    private static final Logger log = LoggerFactory.getLogger("OPERATION");

    @Autowired(required = false)
    private SysOperationLogMapper logMapper;

    @Pointcut("execution(public * com.senzhi.service..*Service.*(..))")
    public void servicePoint() { }

    @Around("servicePoint()")
    public Object around(ProceedingJoinPoint pjp) throws Throwable {
        long start = System.currentTimeMillis();
        String className = pjp.getTarget().getClass().getSimpleName();
        String method = pjp.getSignature().getName();
        String args = sanitizeArguments(className, method, pjp.getArgs());

        HttpServletRequest req = null;
        SysUser user = null;
        try {
            ServletRequestAttributes attr = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attr != null) {
                req = attr.getRequest();
                user = SessionUtil.getUser(req);
            }
        } catch (Exception e) {
            // 读取请求上下文失败时按匿名记录，不影响业务主流程
            log.debug("操作日志读取请求上下文失败，按匿名记录: {}", e.getMessage());
        }

        String status = "SUCCESS";
        String errMsg = null;
        Object result = null;
        try {
            result = pjp.proceed();
        } catch (Throwable e) {
            status = "FAIL";
            errMsg = e.getMessage();
            throw e;
        } finally {
            long cost = System.currentTimeMillis() - start;
            log.info("[OP] user={}({}) class={} method={} cost={}ms status={} args={} err={}",
                    user == null ? "ANON" : user.getUsername(),
                    user == null ? "-" : user.getUserId(),
                    className, method, cost, status, args, errMsg);

            // 写库：失败不影响业务
            if (logMapper != null && isBusinessMethod(method)) {
                try {
                    SysOperationLog entity = new SysOperationLog();
                    entity.setOperatorId(user == null ? null : user.getUserId());
                    entity.setOperation(className + "." + method);
                    entity.setTargetType(className.replace("ServiceImpl", "").replace("Service", ""));
                    entity.setTargetId(firstInt(pjp.getArgs()));
                    entity.setDetail(truncate(args, 1900));
                    entity.setResult(status);
                    entity.setFailReason(truncate(errMsg, 480));
                    entity.setCreatedAt(LocalDateTime.now());
                    logMapper.insert(entity);
                } catch (Exception e) {
                    log.warn("操作日志落库失败: {}", e.getMessage());
                }
            }
        }
        return result;
    }

    /** 只记录写操作，查询不入库 */
    private boolean isBusinessMethod(String method) {
        return method != null && method.matches(
                "^(create|update|delete|save|insert|audit|publish|accept|reject|submit|assign|"
                + "disable|enable|reset|batch|reply|close|cancel|add|remove|bind|unbind|"
                + "link|verify|change|register).*");
    }

    private Integer firstInt(Object[] args) {
        if (args == null) return null;
        for (Object a : args) {
            if (a instanceof Integer) return (Integer) a;
        }
        return null;
    }

    private String sanitizeArguments(String className, String method, Object[] args) {
        if (args == null) return "[]";
        Object[] safe = new Object[args.length];
        boolean passwordOperation = className.contains("SysUserService")
                && ("create".equals(method) || "changePassword".equals(method));
        for (int i = 0; i < args.length; i++) {
            Object arg = args[i];
            if (arg == null) safe[i] = null;
            else if (passwordOperation && arg instanceof String) safe[i] = "***";
            else if (arg instanceof java.math.BigDecimal) safe[i] = "[NUMBER]";
            else safe[i] = String.valueOf(arg);
        }
        return Arrays.toString(safe);
    }

    private String truncate(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }
}
