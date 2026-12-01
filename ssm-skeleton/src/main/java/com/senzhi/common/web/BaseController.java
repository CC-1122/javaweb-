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
 */
public abstract class BaseController {

    protected final Logger log = LoggerFactory.getLogger(getClass());

    /** 获取当前登录用户 */
    protected SysUser currentUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return SessionUtil.getUser(session);
    }
    protected SysUser currentUserOrThrow(HttpServletRequest request) {
        return SessionUtil.requireUser(request);
    }

    /** 快捷返回 */
    protected <T> Result<T> success()                 { return Result.ok(); }
    protected <T> Result<T> success(T data)           { return Result.ok(data); }
    protected <T> Result<T> success(String msg, T data){ return Result.ok(msg, data); }
    protected <T> Result<T> fail(String msg)          { return Result.fail(msg); }
    protected <T> Result<T> fail(int code, String msg){ return Result.fail(code, msg); }

    /**
     * PageHelper 分页包装
     * 用法：在 Service 里先 PageHelper.startPage(pageNum, pageSize)，然后 select... 返回 List。
     *       Controller 调 this.toPage(list) 即可。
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
    protected int getIntParam(HttpServletRequest req, String name, int def) {
        String v = req.getParameter(name);
        if (v == null || v.isEmpty()) return def;
        try { return Integer.parseInt(v); } catch (NumberFormatException e) { return def; }
    }
    protected String getParam(HttpServletRequest req, String name, String def) {
        String v = req.getParameter(name);
        return (v == null || v.isEmpty()) ? def : v;
    }
}
