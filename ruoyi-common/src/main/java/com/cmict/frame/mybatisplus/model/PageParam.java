package com.cmict.frame.mybatisplus.model;

import java.io.Serializable;

/**
 * 兼容旧系统分页参数。
 */
public class PageParam implements Serializable {

    private static final long serialVersionUID = 1L;

    private long currentPage = 1;
    private long pageSize = 10;

    /**
     * 1 升序，0 降序（旧系统用法）
     */
    private Integer ascFlag = 1;

    public long getCurrentPage() {
        return currentPage;
    }

    public void setCurrentPage(long currentPage) {
        this.currentPage = currentPage;
    }

    public long getPageSize() {
        return pageSize;
    }

    public void setPageSize(long pageSize) {
        this.pageSize = pageSize;
    }

    public Integer getAscFlag() {
        return ascFlag;
    }

    public void setAscFlag(Integer ascFlag) {
        this.ascFlag = ascFlag;
    }
}
