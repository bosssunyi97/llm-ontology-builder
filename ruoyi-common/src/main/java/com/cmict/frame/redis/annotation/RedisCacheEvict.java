package com.cmict.frame.redis.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 兼容旧系统的缓存删除注解（占位，不提供 AOP 实现）。
 */
@Target({ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface RedisCacheEvict {

    String name();

    String key();

    boolean batch() default false;
}
