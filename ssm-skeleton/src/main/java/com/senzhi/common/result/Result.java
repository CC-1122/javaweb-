package com.senzhi.common.result;

import java.io.Serializable;

/**
 * 统一 API 返回格式
 * 约定：所有 Controller /api/** 返回此类型
 *
 * 响应码约定：
 *   0      成功
 *   400+   客户端错误（参数校验、业务冲突）
 *   401    未登录
 *   403    无权限
 *   404    资源不存在
 *   500    服务端异常
 */
public class Result<T> implements Serializable {

    private int code;
    private String msg;
    private T data;

    // ---------- 构造 ----------
    public Result() {}
    public Result(int code, String msg, T data) {
        this.code = code; this.msg = msg; this.data = data;
    }

    // ---------- 静态工厂 ----------
    public static <T> Result<T> ok() {
        return new Result<>(0, "success", null);
    }
    public static <T> Result<T> ok(T data) {
        return new Result<>(0, "success", data);
    }
    public static <T> Result<T> ok(String msg, T data) {
        return new Result<>(0, msg, data);
    }
    public static <T> Result<T> fail(int code, String msg) {
        return new Result<>(code, msg, null);
    }
    public static <T> Result<T> fail(String msg) {
        return fail(500, msg);
    }
    public static <T> Result<T> unauthorized() {
        return fail(401, "未登录或会话已过期，请重新登录");
    }
    public static <T> Result<T> forbidden() {
        return fail(403, "无权限访问该资源");
    }
    public static <T> Result<T> notFound() {
        return fail(404, "资源不存在");
    }
    public static <T> Result<T> badRequest(String msg) {
        return fail(400, msg);
    }

    // ---------- getter / setter ----------
    public int getCode()   { return code; }
    public void setCode(int code) { this.code = code; }
    public String getMsg() { return msg; }
    public void setMsg(String msg) { this.msg = msg; }
    public T getData()     { return data; }
    public void setData(T data) { this.data = data; }

    public boolean isSuccess() { return code == 0; }
}
