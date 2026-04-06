package com.cmict.dbapi.constant;

/**
 * 指标数据是否挂接
 *
 * @author system
 * @since 2025-12-16
 */
public enum HookStatusEnum {

    HOOK("已挂接", "HOOK"),
    NOT_HOOK("未挂接", "NOT_HOOK");

    private String name;
    private String code;

    HookStatusEnum(String name, String code) {
        this.name = name;
        this.code = code;
    }
    
    public String getName() {
        return name;
    }
    
    public String getCode() {
        return code;
    }
    
    /**
     * 根据编码获取枚举
     */
    public static HookStatusEnum getByCode(String code) {
        for (HookStatusEnum dataSource : values()) {
            if (dataSource.getCode().equals(code)) {
                return dataSource;
            }
        }
        return null;
    }
    
    /**
     * 根据编码获取名称
     */
    public static String getNameByCode(String code) {
        HookStatusEnum dataSource = getByCode(code);
        return dataSource != null ? dataSource.getName() : null;
    }
}