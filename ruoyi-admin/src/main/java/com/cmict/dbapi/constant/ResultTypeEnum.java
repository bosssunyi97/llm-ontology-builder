package com.cmict.dbapi.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 返回结果类型 枚举类
 *
 * @author wangzh
 * @version 2023/8/18
 * @since 2023/8/18
 */
@Getter
@AllArgsConstructor
public enum ResultTypeEnum {

    /**
     * Null
     */
    NULL("Null"),

    /**
     * Object
     */
    OBJECT("Object"),

    /**
     * Map
     */
    MAP("Map"),

    /**
     * List-Object
     */
    LIST_OBJECT("List<Object>"),

    /**
     * List-Map
     */
    LIST_MAP("List<Map>"),

    /**
     * Page
     */
    PAGE("Page"),

    LIST_EXCEL("List<EXCEL>");

    private String type;

    public static ResultTypeEnum getEnum(String type) {
        for (ResultTypeEnum e : values()) {
            if (e.type.equalsIgnoreCase(type)) {
                return e;
            }
        }
        return NULL;
    }
}
