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
 */
public class SessionUtil {

    public static final String LOGIN_USER_KEY = "LOGIN_USER";

    public static void putUser(HttpSession session, SysUser user) {
        session.setAttribute(LOGIN_USER_KEY, user);
    }

    public static SysUser getUser(HttpSession session) {
        if (session == null) return null;
        return (SysUser) session.getAttribute(LOGIN_USER_KEY);
    }

    public static SysUser getUser(HttpServletRequest request) {
        return getUser(request.getSession(false));
    }

    public static boolean isLogin(HttpServletRequest request) {
        return getUser(request) != null;
    }

    public static void logout(HttpSession session) {
        if (session != null) session.invalidate();
    }

    /** 便捷: 未登录抛异常 */
    public static SysUser requireUser(HttpServletRequest request) {
        SysUser u = getUser(request);
        if (u == null) {
            throw new com.senzhi.common.result.BusinessException(401, "未登录，请先登录");
        }
        return u;
    }
}
