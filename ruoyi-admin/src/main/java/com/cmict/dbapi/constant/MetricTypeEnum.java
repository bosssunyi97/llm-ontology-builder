package com.cmict.dbapi.constant;

/**
 * 指标类型枚举
 *
 * @author system
 * @since 2025-12-16
 */
public enum MetricTypeEnum {
    
    SINGLE_LEVEL("单值指标", "SINGLE_LEVEL"),
    MULTI_LEVEL("多维指标", "MULTI_LEVEL");
    
    private String name;
    private String code;
    
    MetricTypeEnum(String name, String code) {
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
    public static MetricTypeEnum getByCode(String code) {
        for (MetricTypeEnum metricType : values()) {
            if (metricType.getCode().equals(code)) {
                return metricType;
            }
        }
        return null;
    }
    
    /**
     * 根据编码获取名称
     */
    public static String getNameByCode(String code) {
        MetricTypeEnum metricType = getByCode(code);
        return metricType != null ? metricType.getName() : null;
    }
}