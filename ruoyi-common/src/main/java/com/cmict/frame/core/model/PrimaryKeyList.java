package com.cmict.frame.core.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 兼容旧系统的批量主键请求对象。
 */
public class PrimaryKeyList implements Serializable {

    private static final long serialVersionUID = 1L;

    private List<Long> idList = new ArrayList<>();

    public PrimaryKeyList() {
    }

    public PrimaryKeyList(List<Long> idList) {
        this.idList = idList;
    }

    public List<Long> getIdList() {
        return idList;
    }

    public void setIdList(List<Long> idList) {
        this.idList = idList;
    }
}
