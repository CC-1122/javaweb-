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
 *
 * <p>解决的问题：操作日志（谁、什么时候、对哪条数据、做了什么、成功还是失败）
 * 如果写在每个 Service 方法里会大量重复并污染业务代码；此处用 AOP 统一织入，
 * 业务代码只关心业务，审计信息由切面旁路采集。</p>
 *
 * <p>切点表达式含义：{@code execution(public * com.senzhi.service..*Service.*(..))}
 * —— com.senzhi.service 包及其任意子包下、类名以 Service 结尾的 Bean，
 * 其所有 public 方法、任意参数、任意返回值。</p>
 *
 * <p>通知类型：{@code @Around}（环绕通知）。它是唯一能在方法前后都插入逻辑、
 * 且能拿到返回值与捕获异常的通知类型，因此可以同时统计耗时、判断成功/失败、
 * 并在异常时先记账再原样抛出（不吞异常）。</p>
 *
 * <p>记录去向：两处 —— ① SLF4J 名为 "OPERATION" 的 logger（控制台/日志文件）；
 * ② 数据库表 sys_operation_log（通过 SysOperationLogMapper 写入）。
 * 链路位置：DispatcherServlet → Controller → Service（本切面在此环绕）→ Mapper。
 * 切面位于 Controller 之内，因此能通过 RequestContextHolder 读到当前 HttpServletRequest。</p>
 *
 * <p>配置来源：由 spring-mvc.xml / spring-context 的 component-scan 扫描 @Component 生效，
 * 并依赖 &lt;aop:aspectj-autoproxy/&gt; 或 @EnableAspectJAutoProxy 开启代理。</p>
 *
 * @author 森知团队
 */
@Aspect
@Component
public class OperationLogAspect {

    private static final Logger log = LoggerFactory.getLogger("OPERATION");

    @Autowired(required = false)
    private SysOperationLogMapper logMapper;

    /**
     * 声明切点：拦截 com.senzhi.service 包及子包下所有 *Service 的 public 方法。
     *
     * <p>单独抽成 @Pointcut 方法是为了让 @Around 可以按名字引用（servicePoint()），
     * 便于以后多个通知复用同一份切点定义，避免表达式写散导致不一致。</p>
     */
    @Pointcut("execution(public * com.senzhi.service..*Service.*(..))")
    public void servicePoint() { }

    /**
     * 环绕通知：统计耗时、采集操作人与参数、记录成功/失败，并按需写入 sys_operation_log。
     *
     * <p>执行顺序：记录开始时间 → 解析当前登录用户与请求 → pjp.proceed() 执行真实业务
     * → finally 中写日志（无论成功失败都会执行）→ 返回业务结果或原样抛出异常。</p>
     *
     * <p>容错原则：日志采集与落库的任何失败都只降级为 warn/debug 日志，
     * 绝不影响业务主流程与返回值。</p>
     *
     * @param pjp 切点上下文，用于取目标类名、方法名、入参，并驱动真实方法执行
     * @return 被代理方法的原始返回值，不做任何包装或改写
     * @throws Throwable 业务方法自身抛出的异常（记录状态为 FAIL 后原样向上抛出）
     */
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
    /**
     * 按方法名前缀白名单判断是否属于“写操作”，只有写操作才落库。
     *
     * <p>按方法名前缀白名单匹配（create/update/delete/save/audit/publish...），
     * 命中才写 sys_operation_log；get/list/query/count 等读方法只打日志不落库，
     * 防止日志表被高频查询撑爆。</p>
     *
     * @param method 被拦截的 Service 方法名
     * @return true 表示属于写操作、需要落库
     */
    private boolean isBusinessMethod(String method) {
        return method != null && method.matches(
                "^(create|update|delete|save|insert|audit|publish|accept|reject|submit|assign|"
                + "disable|enable|reset|batch|reply|close|cancel|add|remove|bind|unbind|"
                + "link|verify|change|register).*");
    }

    /**
     * 从入参数组中取第一个 Integer，作为日志的 target_id（通常是被操作记录的 id）。
     *
     * @param args 业务方法入参数组，可能为 null
     * @return 第一个 Integer 型入参；没有则返回 null
     */
    private Integer firstInt(Object[] args) {
        if (args == null) return null;
        for (Object a : args) {
            if (a instanceof Integer) return (Integer) a;
        }
        return null;
    }

    /**
     * 入参脱敏后序列化为字符串，供日志与 sys_operation_log.detail 使用。
     *
     * <p>脱敏规则：用户新增/改密方法的字符串入参（通常是明文密码）整体替换为 "***"；
     * BigDecimal 等数值替换为占位标签，避免把大段实体内容写进日志表。
     * 非字符串统一走 String.valueOf，仅用于审计留痕，不用于反序列化。</p>
     *
     * @param className 目标类简单名，用于判定是否为密码类操作
     * @param method    目标方法名
     * @param args      原始入参数组
     * @return 形如 [a, b, c] 的脱敏后字符串；args 为 null 时返回 "[]"
     */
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

    /**
     * 按最大长度截断字符串，防止超长参数导致数据库字段溢出报错。
     *
     * @param s   原始字符串，可为 null
     * @param max 允许的最大字符数
     * @return 截断后的字符串；入参为 null 时返回 null
     */
    private String truncate(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }
}
