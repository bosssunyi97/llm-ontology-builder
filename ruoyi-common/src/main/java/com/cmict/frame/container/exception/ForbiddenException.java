package com.cmict.frame.container.exception;

/**
 * 兼容旧系统：无权限异常。
 */
public class ForbiddenException extends RuntimeException {

    public ForbiddenException() {
        super("无权限");
    }

    public ForbiddenException(String message) {
        super(message);
    }
}
