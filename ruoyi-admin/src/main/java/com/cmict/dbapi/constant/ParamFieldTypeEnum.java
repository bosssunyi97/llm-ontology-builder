package com.cmict.dbapi.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 参数字段类型 枚举类
 *
 * @author wangzh
 * @version 2023/8/22
 * @since 2023/8/22
 */
@Getter
@AllArgsConstructor
public enum ParamFieldTypeEnum {

    /**
     * String
     */
    STRING("String"),

    /**
     * Int
     */
    INT("Int"),

    /**
     * Long
     */
    LONG("Long"),

    /**
     * Double
     */
    DOUBLE("Double"),

    /**
     * Bool
     */
    BOOL("Bool"),

    /**
     * Array-String
     */
    ARRAY_STRING("Array<String>"),

    /**
     * Array-Int
     */
    ARRAY_INT("Array<Int>"),

    /**
     * Array-Long
     */
    ARRAY_LONG("Array<Long>"),

    /**
     * Array-Double
     */
    ARRAY_DOUBLE("Array<Double>");

    private String type;

    public static ParamFieldTypeEnum getEnum(String type) {
        for (ParamFieldTypeEnum e : values()) {
            if (e.type.equalsIgnoreCase(type)) {
                return e;
            }
        }
        return null;
    }
}
