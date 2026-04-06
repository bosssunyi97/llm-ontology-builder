package com.cmict.frame.mybatisplus.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cmict.frame.core.model.HttpResult;
import com.cmict.frame.mybatisplus.model.PageData;

/**
 * 迁移模块 Controller 基类（兼容旧系统）。
 */
public class BaseController {

    protected HttpResult convertBoolean(boolean ok, String errorMsg) {
        return ok ? HttpResult.success() : HttpResult.error(errorMsg);
    }

    protected <T> HttpResult<PageData<T>> convertPage(Page<T> page) {
        PageData<T> data = new PageData<>(page.getTotal(), page.getCurrent(), page.getSize(), page.getRecords());
        return HttpResult.success(data);
    }
}
