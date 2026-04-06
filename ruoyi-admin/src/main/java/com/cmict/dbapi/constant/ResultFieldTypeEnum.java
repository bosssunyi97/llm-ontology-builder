package com.cmict.dbapi.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 返回结果字段类型 枚举类
 *
 * @author wangzh
 * @version 2023/8/22
 * @since 2023/8/22
 */
@Getter
@AllArgsConstructor
public enum ResultFieldTypeEnum {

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
    BOOL("Bool");

    private String type;

    public static ResultFieldTypeEnum getEnum(String type) {
        for (ResultFieldTypeEnum e : values()) {
            if (e.type.equalsIgnoreCase(type)) {
                return e;
            }
        }
        return null;
    }
}
