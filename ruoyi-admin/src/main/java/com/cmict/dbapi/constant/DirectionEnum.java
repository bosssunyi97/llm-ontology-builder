package com.cmict.dbapi.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum DirectionEnum {

    UP("UP", "上移"),
    DOWN("DOWN", "下移");

    private String value;
    private String description;

    public static DirectionEnum fromValue(String value) {
        for (DirectionEnum dir : values()) {
            if (dir.value.equals(value)) {
                return dir;
            }
        }
        throw new IllegalArgumentException("Invalid direction: " + value);
    }

}
