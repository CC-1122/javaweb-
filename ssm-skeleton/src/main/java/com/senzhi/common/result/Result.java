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
 *
 * <p>解决的问题：如果每个接口各自返回 Map 或裸对象，前端要写无数种解析分支；
 * 统一成 code/msg/data 三段式后，前端只需在一个拦截器里判断 code 即可。</p>
 *
 * <p>链路位置：由 Controller 作为返回值产出 → Spring MVC 通过 Jackson 序列化为 JSON
 * → 前端统一拦截器解析 code。异常路径下由 GlobalExceptionHandler 构造本类型返回，
 * 因此成功与失败对前端是同一种结构。注意 HTTP 状态码通常仍是 200（405 除外），
 * 业务成败以 code 为准。</p>
 *
 * <p>code 约定（全局一致，勿随意新增）：0 成功；400 参数/业务校验失败；
 * 401 未登录或会话过期；403 无权限；404 资源不存在；405 方法不支持；500 服务端异常。</p>
 *
 * @param <T> 业务数据类型
 * @author 森知团队
 */
public class Result<T> implements Serializable {

    /** 业务状态码：0 表示成功，非 0 见类头约定；前端据此判断成败，不看 HTTP 状态码。 */
    private int code;
    /** 提示文案：成功时一般为 "success"，失败时是可直接提示给用户的原因。 */
    private String msg;
    /** 业务数据载荷：成功时为业务对象或集合，失败时固定为 null。 */
    private T data;

    // ---------- 构造 ----------
    /**
     * 无参构造。供 Jackson 反序列化或框架反射实例化使用，一般不直接调用。
     */
    public Result() {}
    /**
     * 全参构造。通常在静态工厂方法内部使用，业务代码优先用 ok / fail 系列。
     *
     * @param code 业务状态码，0 表示成功
     * @param msg  提示文案
     * @param data 业务数据，可为 null
     */
    public Result(int code, String msg, T data) {
        this.code = code; this.msg = msg; this.data = data;
    }

    // ---------- 静态工厂 ----------
    /**
     * 成功但无数据返回（如删除、更新操作）。
     *
     * @param <T> 业务数据类型
     * @return code=0、msg="success"、data=null 的结果
     */
    public static <T> Result<T> ok() {
        return new Result<>(0, "success", null);
    }
    /**
     * 成功并携带数据（最常用）。
     *
     * @param data 业务数据，可为 null
     * @param <T>  业务数据类型
     * @return code=0、msg="success"、data 为传入值的结果
     */
    public static <T> Result<T> ok(T data) {
        return new Result<>(0, "success", data);
    }
    /**
     * 成功、自定义提示文案并携带数据。
     *
     * @param msg  自定义成功提示，如“保存成功”
     * @param data 业务数据，可为 null
     * @param <T>  业务数据类型
     * @return code=0 的结果
     */
    public static <T> Result<T> ok(String msg, T data) {
        return new Result<>(0, msg, data);
    }
    /**
     * 失败（自定义业务码）。data 固定为 null。
     *
     * @param code 非 0 业务码，遵循类头约定
     * @param msg  失败原因
     * @param <T>  业务数据类型
     * @return code 为传入值的结果
     */
    public static <T> Result<T> fail(int code, String msg) {
        return new Result<>(code, msg, null);
    }
    /**
     * 失败（默认业务码 500），用于未细分错误类型的场景。
     *
     * @param msg 失败原因
     * @param <T> 业务数据类型
     * @return code=500 的结果
     */
    public static <T> Result<T> fail(String msg) {
        return fail(500, msg);
    }
    /**
     * 401 未登录/会话过期。AuthFilter 拦截未登录请求、GlobalExceptionHandler
     * 处理 BusinessException(401) 时使用。
     *
     * @param <T> 业务数据类型
     * @return code=401 的结果
     */
    public static <T> Result<T> unauthorized() {
        return fail(401, "未登录或会话已过期，请重新登录");
    }
    /**
     * 403 无权限。AuthInterceptor 角色校验不通过时使用。
     *
     * @param <T> 业务数据类型
     * @return code=403 的结果
     */
    public static <T> Result<T> forbidden() {
        return fail(403, "无权限访问该资源");
    }
    /**
     * 404 资源不存在。
     *
     * @param <T> 业务数据类型
     * @return code=404 的结果
     */
    public static <T> Result<T> notFound() {
        return fail(404, "资源不存在");
    }
    /**
     * 400 请求参数不合法（参数校验失败、缺少必填参数、类型不匹配等）。
     *
     * @param msg 具体是哪个参数出了什么问题
     * @param <T> 业务数据类型
     * @return code=400 的结果
     */
    public static <T> Result<T> badRequest(String msg) {
        return fail(400, msg);
    }

    // ---------- getter / setter ----------
    /** @return 业务状态码，0 表示成功 */
    public int getCode()   { return code; }
    /** @param code 业务状态码，0 表示成功 */
    public void setCode(int code) { this.code = code; }
    /** @return 提示文案 */
    public String getMsg() { return msg; }
    /** @param msg 提示文案 */
    public void setMsg(String msg) { this.msg = msg; }
    /** @return 业务数据载荷，失败时为 null */
    public T getData()     { return data; }
    /** @param data 业务数据载荷 */
    public void setData(T data) { this.data = data; }

    /**
     * 便捷判断是否成功，等价于 code == 0。
     *
     * @return true 表示本次调用成功
     */
    public boolean isSuccess() { return code == 0; }
}
