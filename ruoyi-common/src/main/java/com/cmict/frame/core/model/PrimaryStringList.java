package com.cmict.frame.core.model;

import jakarta.validation.constraints.NotEmpty;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 兼容旧系统：字符串主键集合。
 */
public class PrimaryStringList implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotEmpty(message = "ID不能为空")
    private List<String> idList = new ArrayList<>();

    public PrimaryStringList() {
    }

    public PrimaryStringList(List<String> idList) {
        this.idList = idList;
    }

    public List<String> getIdList() {
        return idList;
    }

    public void setIdList(List<String> idList) {
        this.idList = idList;
    }
}
