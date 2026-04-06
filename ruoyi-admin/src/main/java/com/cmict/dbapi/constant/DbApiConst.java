package com.cmict.dbapi.constant;

import cn.hutool.core.collection.CollUtil;

import java.util.List;

/**
 * 数据服务常量
 *
 * @author wangzh
 * @version 2023/8/18
 * @since 2023/8/18
 */
public interface DbApiConst {

    /**
     * 当前页参数字段
     */
    String CURRENT_PAGE_FIELD = "currentPage";

    /**
     * 分页大小参数字段
     */
    String PAGE_SIZE_FIELD = "pageSize";

    /**
     * 默认参数字段
     */
    List<String> DEFAULT_PARAM_FIELDS = CollUtil.newArrayList(CURRENT_PAGE_FIELD, PAGE_SIZE_FIELD);

    /**
     * 分页大小最大值
     */
    long MAX_PAGE_SIZE = 1000L;

}
