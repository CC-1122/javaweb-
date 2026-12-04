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
 */
@ControllerAdvice(basePackages = "com.senzhi.controller")
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** 业务异常 */
    @ExceptionHandler(BusinessException.class)
    @ResponseBody
    public Result<?> handleBiz(BusinessException e, HttpServletRequest req) {
        log.warn("业务异常 [{} {}] -> code={}, msg={}", req.getMethod(), req.getRequestURI(), e.getCode(), e.getMessage());
        return Result.fail(e.getCode(), e.getMessage());
    }

    /** 参数绑定失败 */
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
    @ExceptionHandler(MissingServletRequestParameterException.class)
    @ResponseBody
    public Result<?> handleMissing(MissingServletRequestParameterException e) {
        return Result.badRequest("缺少必填参数: " + e.getParameterName());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseBody
    public Result<?> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        return Result.badRequest("参数 " + e.getName() + " 格式不正确");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseBody
    public Result<?> handleUnreadable() {
        return Result.badRequest("请求 JSON 格式不正确或字段类型不匹配");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    @ResponseBody
    @ResponseStatus(HttpStatus.METHOD_NOT_ALLOWED)
    public Result<?> handleMethodNotAllowed(HttpRequestMethodNotSupportedException e) {
        return Result.fail(405, "该接口不支持 " + e.getMethod() + " 请求");
    }

    /** 404 */
    @ExceptionHandler(NoHandlerFoundException.class)
    @ResponseBody
    public Result<?> handle404() { return Result.notFound(); }

    /** 兜底：其它异常 */
    @ExceptionHandler(Exception.class)
    @ResponseBody
    public Result<?> handleOther(Exception e, HttpServletRequest req) {
        log.error("未处理异常 [{} {}]", req.getMethod(), req.getRequestURI(), e);
        return Result.fail(500, "服务器暂时无法处理该请求，请稍后重试");
    }
}
