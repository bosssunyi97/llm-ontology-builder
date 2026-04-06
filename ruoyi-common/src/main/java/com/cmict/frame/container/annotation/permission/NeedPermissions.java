package com.cmict.frame.container.annotation.permission;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 兼容旧系统的权限注解。
 *
 * 注意：目前仅用于让迁移代码先编译/启动，不包含权限拦截逻辑。
 * 如需真正鉴权，建议逐步迁移为若依的 @PreAuthorize("@ss.hasPermi('xxx')")。
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface NeedPermissions {

    String[] value();

    Logic logic() default Logic.ALL;
}
