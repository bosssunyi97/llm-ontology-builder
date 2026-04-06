package com.cmict.frame.mybatisplus.util;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.cmict.frame.mybatisplus.model.PageData;

/**
 * MyBatis-Plus 分页对象转换工具（兼容旧系统）。
 */
public class PageUtil {

    private PageUtil() {
    }

    public static <T> PageData<T> convert(IPage<T> page) {
        if (page == null) {
            return new PageData<>(0L, 1L, 10L, java.util.Collections.emptyList());
        }
        return new PageData<>(page.getTotal(), page.getCurrent(), page.getSize(), page.getRecords());
    }
}
