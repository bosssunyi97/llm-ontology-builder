package com.cmict.frame.redis.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.concurrent.TimeUnit;

/**
 * 兼容旧系统的缓存注解（占位，不提供 AOP 实现）。
 */
@Target({ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface RedisCached {

    String name();

    String key();

    String unless() default "";

    long expires() default 0;

    TimeUnit timeUnit() default TimeUnit.SECONDS;
}
