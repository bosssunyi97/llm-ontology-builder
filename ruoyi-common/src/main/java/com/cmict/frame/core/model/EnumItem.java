package com.cmict.frame.core.model;

import java.io.Serializable;

/**
 * 简单键值对枚举项（兼容旧系统结构）。
 */
public class EnumItem<K, V> implements Serializable {

    private static final long serialVersionUID = 1L;

    private K key;
    private V value;

    public EnumItem() {
    }

    public EnumItem(K key, V value) {
        this.key = key;
        this.value = value;
    }

    public K getKey() {
        return key;
    }

    public void setKey(K key) {
        this.key = key;
    }

    public V getValue() {
        return value;
    }

    public void setValue(V value) {
        this.value = value;
    }
}
