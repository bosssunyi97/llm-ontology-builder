package com.cmict.dbapi.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 数据库类型 枚举类
 *
 * @author wangzh
 * @version 2023/8/18
 * @since 2023/8/18
 */
@Getter
@AllArgsConstructor
@Deprecated
public enum DbTypeEnum {

    /**
     * MySQL
     */
    MYSQL("MySQL"),

    /**
     * PostgreSQL
     */
    PG_SQL("PostgreSQL");

    private String type;

    public static DbTypeEnum getEnum(String type) {
        for (DbTypeEnum e : values()) {
            if (e.type.equalsIgnoreCase(type)) {
                return e;
            }
        }
        return null;
    }
}
