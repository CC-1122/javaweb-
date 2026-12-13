package com.senzhi.common.web;

import com.senzhi.common.result.PageResult;
import com.senzhi.entity.SysUser;
import com.senzhi.common.result.Result;
import com.github.pagehelper.PageInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

/**
 * BaseController —— 所有 Controller 继承此类
 * 提供常用辅助方法：当前用户、分页包装、成功/失败快捷返回
 *
 * <p>解决的问题：每个 Controller 都要写“取当前用户 / 包装分页 / 拼 Result”
 * 这类样板代码，抽到基类后子类只关心业务参数与 Service 调用。</p>
 *
 * <p>链路位置：位于链路最末端的 Controller 层。继承本类后，
 * 返回值统一为 Result（由 Jackson 序列化）；取用户依赖 AuthFilter 已写入 Session 的
 * 登录对象，因此本类默认请求已经过鉴权。</p>
 *
 * <p>配置来源：无独立配置，靠 Java 继承生效；log 字段按子类实际类型创建 logger，
 * 便于在日志中直接看到是哪个 Controller 打的。</p>
 *
 * @author 森知团队
 */
public abstract class BaseController {

    /**
     * 子类专属 logger：用 getClass() 取名，因此日志中的 logger 名就是真实 Controller 类名，
     * 比固定用 BaseController 更利于按类过滤日志。
     */
    protected final Logger log = LoggerFactory.getLogger(getClass());

    /** 获取当前登录用户 */
    /**
     * 获取当前登录用户。
     *
     * <p>读不到时返回 null 而不抛异常，适用于“登录与否都要能走”的公开接口
     * （例如公开列表页需要知道当前用户是否已点赞）。</p>
     *
     * @param request 当前请求
     * @return 登录用户；未登录或 Session 已过期时返回 null
     */
    protected SysUser currentUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return SessionUtil.getUser(session);
    }
    /**
     * 获取当前登录用户，未登录直接抛异常。
     *
     * <p>适用于必须登录才能继续的业务接口；抛出后由 GlobalExceptionHandler
     * 转成 code=401 的 JSON。</p>
     *
     * @param request 当前请求
     * @return 登录用户，保证非 null
     * @throws com.senzhi.common.result.BusinessException 未登录时抛 401
     */
    protected SysUser currentUserOrThrow(HttpServletRequest request) {
        return SessionUtil.requireUser(request);
    }

    /** 快捷返回 */
    /**
     * 快捷返回：成功且无数据。
     *
     * @param <T> 业务数据类型
     * @return code=0 的空结果
     */
    protected <T> Result<T> success()                 { return Result.ok(); }
    /**
     * 快捷返回：成功并携带数据。
     *
     * @param data 业务数据
     * @param <T>  业务数据类型
     * @return code=0 的结果
     */
    protected <T> Result<T> success(T data)           { return Result.ok(data); }
    /**
     * 快捷返回：成功、自定义提示并携带数据。
     *
     * @param msg  成功提示
     * @param data 业务数据
     * @param <T>  业务数据类型
     * @return code=0 的结果
     */
    protected <T> Result<T> success(String msg, T data){ return Result.ok(msg, data); }
    /**
     * 快捷返回：失败（默认 code=500）。
     *
     * @param msg 失败原因
     * @param <T> 业务数据类型
     * @return code=500 的结果
     */
    protected <T> Result<T> fail(String msg)          { return Result.fail(msg); }
    /**
     * 快捷返回：失败（自定义业务码）。
     *
     * @param code 业务码，如 400/403/404
     * @param msg  失败原因
     * @param <T>  业务数据类型
     * @return code 为传入值的结果
     */
    protected <T> Result<T> fail(int code, String msg){ return Result.fail(code, msg); }

    /**
     * PageHelper 分页包装
     * 用法：在 Service 里先 PageHelper.startPage(pageNum, pageSize)，然后 select... 返回 List。
     *       Controller 调 this.toPage(list) 即可。
     *
     * <p>原理：PageHelper 会把分页信息挂在返回的 List 上（Page 子类），
     * PageInfo 从该 List 中取出 total/pages 等元数据；因此<b>必须紧接着</b>
     * 对同一个 List 调用本方法，中间不能拷贝成新的 ArrayList，否则总数会丢失、退化为当前页条数。</p>
     *
     * @param list Service 返回的当前页数据（须是 PageHelper 拦截后的 List）
     * @param <T>  元素类型
     * @return Result 包裹的 PageResult，code=0
     */
    protected <T> Result<PageResult<T>> toPage(java.util.List<T> list) {
        PageInfo<T> info = new PageInfo<>(list);
        PageResult<T> pr = new PageResult<>(
            info.getTotal(),
            info.getPageNum(),
            info.getPageSize(),
            info.getPages(),
            info.getList()
        );
        return Result.ok(pr);
    }

    /** 从 request 获取 int 参数，带默认值 */
    /**
     * 从 request 获取 int 参数，带默认值。
     *
     * <p>与 @RequestParam 的区别：参数缺失或不是数字时<b>不报错</b>，
     * 直接回退到默认值，适合分页页码这类“缺了也能跑”的可选参数。</p>
     *
     * @param req  当前请求
     * @param name 参数名
     * @param def  参数缺失或非法时返回的默认值
     * @return 解析后的整数，或默认值
     */
    protected int getIntParam(HttpServletRequest req, String name, int def) {
        String v = req.getParameter(name);
        if (v == null || v.isEmpty()) return def;
        try { return Integer.parseInt(v); } catch (NumberFormatException e) { return def; }
    }
    /**
     * 从 request 获取字符串参数，带默认值（空白字符串同样视为“未传”）。
     *
     * @param req  当前请求
     * @param name 参数名
     * @param def  参数缺失或为空串时返回的默认值
     * @return 参数值或默认值
     */
    protected String getParam(HttpServletRequest req, String name, String def) {
        String v = req.getParameter(name);
        return (v == null || v.isEmpty()) ? def : v;
    }
}
