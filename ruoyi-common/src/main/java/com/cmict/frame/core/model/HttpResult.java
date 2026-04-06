package com.cmict.frame.core.model;

import java.io.Serializable;

/**
 * 兼容旧系统的统一返回对象。
 *
 * 说明：为迁移模块提供最小适配层，建议新代码逐步迁移到若依的 AjaxResult。
 */
public class HttpResult<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    private int code;
    private String msg;
    private T data;

    public HttpResult() {
    }

    public HttpResult(int code, String msg, T data) {
        this.code = code;
        this.msg = msg;
        this.data = data;
    }

    public static <T> HttpResult<T> success() {
        return new HttpResult<>(200, "success", null);
    }

    public static <T> HttpResult<T> success(T data) {
        return new HttpResult<>(200, "success", data);
    }

    public static <T> HttpResult<T> error(String msg) {
        return new HttpResult<>(500, msg, null);
    }

    public static <T> HttpResult<T> error(int code, String msg) {
        return new HttpResult<>(code, msg, null);
    }

    public int getCode() {
        return code;
    }

    public void setCode(int code) {
        this.code = code;
    }

    public String getMsg() {
        return msg;
    }

    public void setMsg(String msg) {
        this.msg = msg;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }
}
