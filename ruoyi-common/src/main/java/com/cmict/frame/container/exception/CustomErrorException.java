package com.cmict.frame.container.exception;

/**
 * 自定义业务错误异常（迁移适配用）。
 */
public class CustomErrorException extends RuntimeException {

    private final int code;

    public CustomErrorException(int code) {
        this(code, null);
    }

    public CustomErrorException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int getCode() {
        return code;
    }
}
