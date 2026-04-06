package com.cmict.dbapi.excelaop;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
/**
 * 暂时没用
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ExcelExport {
    String fileName() default "导出数据.xlsx";  // 导出文件名
    Class<?> dataType();  // 导出数据类型
    String sheetName() default "数据";  // Sheet名称
}