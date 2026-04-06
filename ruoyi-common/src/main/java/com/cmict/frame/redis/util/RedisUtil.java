package com.cmict.frame.redis.util;

import com.alibaba.fastjson2.JSON;
import com.cmict.common.core.redis.RedisCache;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 迁移模块 Redis 工具类适配：基于若依的 RedisCache。
 */
@Component
public class RedisUtil {

    @Autowired
    private RedisCache redisCache;

    public Boolean hasKey(String key) {
        return redisCache.hasKey(key);
    }

    public Boolean hasKey(String prefix, String key) {
        return redisCache.hasKey(prefix + key);
    }

    public <T> T getObject(String key, Class<T> clazz) {
        return redisCache.getCacheObject(key, clazz);
    }

    public <T> T getObject(String prefix, String key, Class<T> clazz) {
        return redisCache.getCacheObject(prefix + key, clazz);
    }

    @SuppressWarnings("unchecked")
    public <T> List<T> getList(String prefix, String key, Class<T> clazz) {
        List<Object> list = (List<Object>) redisCache.getCacheList(prefix + key);
        if (list == null || list.isEmpty()) {
            return java.util.Collections.emptyList();
        }
        if (clazz == null || clazz == Object.class) {
            return (List<T>) list;
        }
        List<T> result = new ArrayList<>(list.size());
        for (Object item : list) {
            if (item == null) {
                result.add(null);
                continue;
            }
            if (clazz.isInstance(item)) {
                result.add(clazz.cast(item));
            } else {
                result.add(JSON.parseObject(JSON.toJSONString(item), clazz));
            }
        }
        return result;
    }

    public void put(String key, Object value, long timeout, TimeUnit unit) {
        redisCache.setCacheObject(key, value, (int) timeout, unit);
    }

    public void put(String prefix, String key, Object value, long timeout, TimeUnit unit) {
        redisCache.setCacheObject(prefix + key, value, (int) timeout, unit);
    }

    public void delete(String key) {
        redisCache.deleteObject(key);
    }

    public void delete(String prefix, String key) {
        redisCache.deleteObject(prefix + key);
    }

    public void delete(String prefix, List<String> keys) {
        if (keys == null || keys.isEmpty()) {
            return;
        }
        List<String> realKeys = new ArrayList<>(keys.size());
        for (String k : keys) {
            realKeys.add(prefix + k);
        }
        redisCache.deleteObject(realKeys);
    }

    public List<String> scan(String prefix) {
        Collection<String> keys = redisCache.keys(prefix + "*");
        return keys == null ? java.util.Collections.emptyList() : new ArrayList<>(keys);
    }
}
