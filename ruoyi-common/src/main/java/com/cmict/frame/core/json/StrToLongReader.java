package com.cmict.frame.core.json;

import com.alibaba.fastjson2.JSONReader;
import com.alibaba.fastjson2.reader.ObjectReader;

import java.lang.reflect.Type;

/**
 * fastjson2 反序列化：String/Number → Long。
 */
public class StrToLongReader implements ObjectReader {

    @Override
    public Object readObject(JSONReader jsonReader, Type fieldType, Object fieldName, long features) {
        if (jsonReader == null) {
            return null;
        }
        if (jsonReader.nextIfNull()) {
            return null;
        }

        Object val = jsonReader.readAny();
        if (val == null) {
            return null;
        }
        if (val instanceof Number) {
            return ((Number) val).longValue();
        }
        String s = val.toString();
        if (s.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
