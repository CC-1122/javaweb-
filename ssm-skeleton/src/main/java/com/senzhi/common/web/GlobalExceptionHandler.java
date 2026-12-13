package com.senzhi.common.web;

import com.senzhi.common.result.BusinessException;
import com.senzhi.common.result.Result;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

import javax.servlet.http.HttpServletRequest;
import java.util.stream.Collectors;

/**
 * 全局异常处理 —— 所有 Controller 异常统一返回 Result JSON
 *
 * <p>解决的问题：如果每个 Controller 都写 try/catch，既重复又容易漏，
 * 一旦漏掉就会把 Tomcat 的 HTML 错误页直接甩给前端 fetch，导致 JSON 解析失败。
 * 本类把 @ExceptionHandler 集中起来，保证任何异常出口都是同一种 JSON 结构。</p>
 *
 * <p>链路位置：DispatcherServlet 捕获 Controller（含拦截器 preHandle）抛出的异常后，
 * 交给本类匹配处理方法。<b>仅对包 com.senzhi.controller 生效</b>
 * （由 @ControllerAdvice 的 basePackages 限定），因为 spring-mvc.xml 中
 * 该包的 Controller 才有 @ResponseBody 语义。Filter 层（AuthFilter）的异常不经此处。</p>
 *
 * <p>映射约定（业务码在响应体 code 里，HTTP 状态码默认仍是 200，仅 405 例外）：</p>
 * <ul>
 *   <li>BusinessException → Result(code=e.getCode()，401/403/404 等)，HTTP 200</li>
 *   <li>BindException / MethodArgumentNotValidException → 400 参数校验失败，HTTP 200</li>
 *   <li>MissingServletRequestParameterException → 400 缺少必填参数，HTTP 200</li>
 *   <li>MethodArgumentTypeMismatchException → 400 参数格式不正确，HTTP 200</li>
 *   <li>HttpMessageNotReadableException → 400 请求 JSON 无法解析，HTTP 200</li>
 *   <li>HttpRequestMethodNotSupportedException → 405（@ResponseStatus 显式设置），HTTP 405</li>
 *   <li>NoHandlerFoundException → 404 资源不存在，HTTP 200</li>
 *   <li>其它 Exception → 500 兜底文案（不暴露堆栈），HTTP 200</li>
 * </ul>
 *
 * <p>配置来源：@ControllerAdvice 注解 + spring-mvc.xml 的 component-scan；
 * 404 分支要真正生效还需 DispatcherServlet 设置 throwExceptionIfNoHandlerFound=true。</p>
 *
 * @author 森知团队
 */
@ControllerAdvice(basePackages = "com.senzhi.controller")
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** 业务异常 */
    /**
     * 业务异常 → Result(code, msg)，HTTP 状态保持 200。
     *
     * <p>这类异常是可预期的（参数不对、无权限、数据不存在），只记 warn 不记 error，
     * 不打印堆栈，避免污染错误日志；错误码由异常自带的 code 决定。
     * AuthInterceptor 抛出的 401/403 也走这里。</p>
     *
     * @param e   业务异常，携带业务码与提示文案
     * @param req 当前请求，仅用于日志记录 method 与 URI
     * @return code=异常自带业务码、data=null 的统一结果
     */
    @ExceptionHandler(BusinessException.class)
    @ResponseBody
    public Result<?> handleBiz(BusinessException e, HttpServletRequest req) {
        log.warn("业务异常 [{} {}] -> code={}, msg={}", req.getMethod(), req.getRequestURI(), e.getCode(), e.getMessage());
        return Result.fail(e.getCode(), e.getMessage());
    }

    /** 参数绑定失败 */
    /**
     * 参数绑定/校验失败 → 400，把所有字段错误拼成一句可读文案。
     *
     * <p>BindException 用于表单/查询参数绑定失败；MethodArgumentNotValidException
     * 用于 @RequestBody + @Valid 校验失败。两者取错误信息的方式一致，
     * 因此合并到一个方法里用 instanceof 分支处理。</p>
     *
     * @param e 绑定异常（两种类型之一）
     * @return code=400，msg 形如“参数校验失败: name: 不能为空; age: 必须大于0”
     */
    @ExceptionHandler({BindException.class, MethodArgumentNotValidException.class})
    @ResponseBody
    public Result<?> handleBind(Exception e) {
        String msg;
        if (e instanceof BindException) {
            msg = ((BindException) e).getBindingResult().getFieldErrors().stream()
                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                .collect(Collectors.joining("; "));
        } else {
            msg = ((MethodArgumentNotValidException) e).getBindingResult().getFieldErrors().stream()
                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                .collect(Collectors.joining("; "));
        }
        return Result.badRequest("参数校验失败: " + msg);
    }

    /** 缺少必填参数 */
    /**
     * 缺少必填请求参数 → 400。
     *
     * <p>典型场景：接口声明了 @RequestParam 但前端没传该参数。</p>
     *
     * @param e 缺少参数异常，可取出缺失的参数名
     * @return code=400，msg 形如“缺少必填参数: speciesId”
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    @ResponseBody
    public Result<?> handleMissing(MissingServletRequestParameterException e) {
        return Result.badRequest("缺少必填参数: " + e.getParameterName());
    }

    /**
     * 参数类型转换失败 → 400。
     *
     * <p>典型场景：路径变量或查询参数声明为 Integer，但前端传了非数字，
     * 如 /api/species/abc 绑定到 int id。</p>
     *
     * @param e 类型不匹配异常，可取出参数名
     * @return code=400，msg 形如“参数 id 格式不正确”
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseBody
    public Result<?> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        return Result.badRequest("参数 " + e.getName() + " 格式不正确");
    }

    /**
     * 请求体无法读取 → 400。
     *
     * <p>典型场景：@RequestBody 的 JSON 语法错误、字段类型对不上、
     * 或 Content-Type 与实际内容不符。此处不回显原始报文，避免泄露内部结构。</p>
     *
     * @return code=400，固定提示文案
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseBody
    public Result<?> handleUnreadable() {
        return Result.badRequest("请求 JSON 格式不正确或字段类型不匹配");
    }

    /**
     * HTTP 方法不支持 → <b>405</b>（本类中唯一显式设置 HTTP 状态码的分支）。
     *
     * <p>例如接口只允许 POST，却收到 GET。响应体 code 也是 405，与 HTTP 状态一致。</p>
     *
     * @param e 方法不支持异常，可取出实际使用的方法名
     * @return code=405，msg 形如“该接口不支持 GET 请求”
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    @ResponseBody
    @ResponseStatus(HttpStatus.METHOD_NOT_ALLOWED)
    public Result<?> handleMethodNotAllowed(HttpRequestMethodNotSupportedException e) {
        return Result.fail(405, "该接口不支持 " + e.getMethod() + " 请求");
    }

    /** 404 */
    /**
     * 找不到处理器 → 404。
     *
     * <p>仅在 DispatcherServlet 配置 throwExceptionIfNoHandlerFound=true 时才会
     * 抛到本类，否则容器会直接返回自带的 404 页面。</p>
     *
     * @return code=404、msg="资源不存在" 的结果，HTTP 状态为 200
     */
    @ExceptionHandler(NoHandlerFoundException.class)
    @ResponseBody
    public Result<?> handle404() { return Result.notFound(); }

    /** 兜底：其它异常 */
    /**
     * 兜底处理：未在上面列出的所有异常 → 500。
     *
     * <p>记录 error 级别完整堆栈便于排查，但对外只返回通用文案，
     * 绝不把异常信息或堆栈暴露给前端。</p>
     *
     * @param e   未预期的异常
     * @param req 当前请求，仅用于日志定位
     * @return code=500、通用提示文案，HTTP 状态保持 200
     */
    @ExceptionHandler(Exception.class)
    @ResponseBody
    public Result<?> handleOther(Exception e, HttpServletRequest req) {
        log.error("未处理异常 [{} {}]", req.getMethod(), req.getRequestURI(), e);
        return Result.fail(500, "服务器暂时无法处理该请求，请稍后重试");
    }
}
