package com.senzhi.common.web;

import com.senzhi.entity.SysUser;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

/**
 * Session 工具 —— 会话登录状态维护
 *
 * 约定：
 *   - 登录成功后 session.setAttribute("LOGIN_USER", user)
 *   - 退出时 session.invalidate()
 *   - 登录状态存在 HttpSession，Cookie 不存敏感信息
 *
 * <p>解决的问题：登录态读写散落在 Filter、Interceptor、Controller、原生 Servlet 中，
 * 如果各写各的 key 就会互相读不到；这里把 key 与存取逻辑收敛到一处，
 * 且所有方法都是 null 安全的（Session 不存在不抛 NPE）。</p>
 *
 * <p>链路位置：作为公共工具被 AuthFilter（读/刷新/注销）、AuthInterceptor（读）、
 * BaseController（读）、JdbcObservationServlet（读）共同调用，
 * 是整条请求链路上登录态的唯一入口。</p>
 *
 * <p>安全要点：用户对象只放在服务端 Session 里，Cookie 仅携带 JSESSIONID，
 * 不在其中存放用户名、角色等敏感信息；Session 失效即视为未登录。</p>
 *
 * @author 森知团队
 */
public class SessionUtil {

    /** Session 中存放登录用户的属性名，全项目唯一，勿改为其它字符串 */
    public static final String LOGIN_USER_KEY = "LOGIN_USER";

    /**
     * 登录成功后把用户写入 Session。
     *
     * <p>不在这里创建 Session，调用方需保证 session 非 null（登录接口中由
     * request.getSession() 创建）。</p>
     *
     * @param session 当前会话
     * @param user    登录成功的用户对象
     */
    public static void putUser(HttpSession session, SysUser user) {
        session.setAttribute(LOGIN_USER_KEY, user);
    }

    /**
     * 从 Session 读取登录用户。
     *
     * @param session 当前会话，可为 null（未创建 Session 的匿名请求）
     * @return 登录用户；session 为 null 或未登录时返回 null
     */
    public static SysUser getUser(HttpSession session) {
        if (session == null) return null;
        return (SysUser) session.getAttribute(LOGIN_USER_KEY);
    }

    /**
     * 从请求读取登录用户（内部用 getSession(false)，不会新建 Session）。
     *
     * <p>这一点很关键：新建 Session 会给匿名请求下发 JSESSIONID，
     * 既浪费内存也可能干扰后续鉴权判断。</p>
     *
     * @param request 当前请求
     * @return 登录用户；未登录时返回 null
     */
    public static SysUser getUser(HttpServletRequest request) {
        return getUser(request.getSession(false));
    }

    /**
     * 判断当前请求是否已登录（等价于 getUser(request) != null）。
     *
     * @param request 当前请求
     * @return true 表示 Session 中存在登录用户
     */
    public static boolean isLogin(HttpServletRequest request) {
        return getUser(request) != null;
    }

    /**
     * 注销登录：让整个 Session 失效。
     *
     * <p>AuthFilter 检测到账号被禁用/删除时也调用本方法强制下线。</p>
     *
     * @param session 待失效的会话，允许为 null（空操作）
     */
    public static void logout(HttpSession session) {
        if (session != null) session.invalidate();
    }

    /** 便捷: 未登录抛异常 */
    /**
     * 便捷方法：取当前用户，未登录直接抛 401 业务异常。
     *
     * <p>供“必须登录”的业务使用，异常由 GlobalExceptionHandler 统一转成 JSON。</p>
     *
     * @param request 当前请求
     * @return 登录用户，保证非 null
     * @throws com.senzhi.common.result.BusinessException 未登录时抛 code=401
     */
    public static SysUser requireUser(HttpServletRequest request) {
        SysUser u = getUser(request);
        if (u == null) {
            throw new com.senzhi.common.result.BusinessException(401, "未登录，请先登录");
        }
        return u;
    }
}
