package com.senzhi.common.result;

/**
 * 业务异常 —— 用于 Controller / Service 抛出可预期的业务错误
 */
public class BusinessException extends RuntimeException {
    private final int code;

    public BusinessException(String msg) { super(msg); this.code = 400; }
    public BusinessException(int code, String msg) { super(msg); this.code = code; }
    public int getCode() { return code; }
}
