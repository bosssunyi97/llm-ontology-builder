package com.cmict.frame.container.exception;

/**
 * 参数错误异常（迁移适配用）。
 */
public class ParamErrorException extends RuntimeException {

    public ParamErrorException(String message) {
        super(message);
    }

    public ParamErrorException(String message, Throwable cause) {
        super(message, cause);
    }
}
