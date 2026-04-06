package com.cmict.frame.admin.model.vo;

import java.io.Serializable;

/**
 * 字典项（迁移适配）。
 */
public class DictItemInfo implements Serializable {

    private static final long serialVersionUID = 1L;

    private String itemValue;
    private String itemName;

    public DictItemInfo() {
    }

    public DictItemInfo(String itemValue, String itemName) {
        this.itemValue = itemValue;
        this.itemName = itemName;
    }

    public String getItemValue() {
        return itemValue;
    }

    public void setItemValue(String itemValue) {
        this.itemValue = itemValue;
    }

    public String getItemName() {
        return itemName;
    }

    public void setItemName(String itemName) {
        this.itemName = itemName;
    }
}
