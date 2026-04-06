package com.cmict.dbapi.constant;

/**
 * 指标数据来源枚举
 *
 * @author system
 * @since 2025-12-16
 */
public enum DataSourceEnum {
    
    STATISTIC_CALCULATION("统计计算", "STATISTIC_CALCULATION"),
    MANUAL_INPUT("人工录入", "MANUAL_INPUT");
    
    private String name;
    private String code;
    
    DataSourceEnum(String name, String code) {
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
    public static DataSourceEnum getByCode(String code) {
        for (DataSourceEnum dataSource : values()) {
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
        DataSourceEnum dataSource = getByCode(code);
        return dataSource != null ? dataSource.getName() : null;
    }
}