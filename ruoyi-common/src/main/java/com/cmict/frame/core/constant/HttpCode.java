package com.cmict.frame.core.constant;

/**
 * 兼容旧系统的 HTTP 语义状态码常量。
 */
public interface HttpCode {

    int OK = 200;
    int BAD_REQUEST = 400;
    int UNAUTHORIZED = 401;
    int FORBIDDEN = 403;
    int NOT_FOUND = 404;
    int METHOD_NOT_ALLOWED = 405;
    int ERROR = 500;
}
