package com.senzhi.common.result;

/**
 * 业务异常 —— 用于 Controller / Service 抛出可预期的业务错误
 *
 * <p>解决的问题：业务校验失败（如“物种已存在”“无权限”）不是系统故障，
 * 不需要打印堆栈到 error 日志，也不该返回 500；用一个带业务码的受控异常
 * 把“可预期失败”和“系统异常”区分开。</p>
 *
 * <p>链路位置：在 Service 或 Controller 中 throw → 沿调用栈上抛 → 被
 * GlobalExceptionHandler#handleBiz 捕获 → 转成 Result(code, msg) JSON 返回前端。
 * AuthInterceptor 也用它表达 401/403，因此拦截器阶段抛出的异常同样走这条链路。</p>
 *
 * <p>注意：继承 RuntimeException（非受检异常），不会污染方法签名；
 * 若某处 catch(Exception) 兜底捕获了它而没重新抛出，会被误当作 500 处理。</p>
 *
 * @author 森知团队
 */
public class BusinessException extends RuntimeException {
    /** 业务状态码，最终会原样写进 Result.code 返回前端 */
    private final int code;

    /**
     * 以默认业务码 400（请求参数/业务校验失败）构造异常。
     *
     * @param msg 错误提示，会直接展示给用户
     */
    public BusinessException(String msg) { super(msg); this.code = 400; }
    /**
     * 指定业务码构造异常。401 未登录、403 无权限、404 不存在等场景使用。
     *
     * @param code 业务状态码，遵循 Result 的 code 约定
     * @param msg  错误提示，会直接展示给用户
     */
    public BusinessException(int code, String msg) { super(msg); this.code = code; }
    /** @return 业务状态码 */
    public int getCode() { return code; }
}
