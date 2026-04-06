package com.cmict.dbapi.excelaop;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
/**
 * 暂时没用
 */
@Configuration
@EnableAspectJAutoProxy
public class ExcelAopConfig {

    @Bean
    public ExcelExportAspect excelExportAspect() {
        return new ExcelExportAspect(new ExcelExportService());
    }
}
