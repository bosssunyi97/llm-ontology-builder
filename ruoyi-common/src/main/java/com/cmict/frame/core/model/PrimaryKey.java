package com.cmict.frame.core.model;

import java.io.Serializable;

/**
 * 兼容旧系统的主键请求对象。
 */
public class PrimaryKey implements Serializable {

    private static final long serialVersionUID = 1L;

    private String id;

    public PrimaryKey() {
    }

    public PrimaryKey(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }
}
