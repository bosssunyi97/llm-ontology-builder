package com.cmict.dbapi.config;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.dynamic.datasource.aop.DynamicDataSourceAnnotationAdvisor;
import com.baomidou.dynamic.datasource.aop.DynamicDataSourceAnnotationInterceptor;
import com.baomidou.dynamic.datasource.processor.DsJakartaHeaderProcessor;
import com.baomidou.dynamic.datasource.processor.DsJakartaSessionProcessor;
import com.baomidou.dynamic.datasource.processor.DsProcessor;
import com.baomidou.dynamic.datasource.processor.DsSpelExpressionProcessor;
import com.baomidou.dynamic.datasource.spring.boot.autoconfigure.DynamicDataSourceAutoConfiguration;
import com.cmict.dbapi.processor.DsDynamicProcessor;
import com.cmict.dbapi.service.IDataSourceService;
import lombok.AllArgsConstructor;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.boot.autoconfigure.AutoConfigureBefore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.expression.BeanFactoryResolver;

/**
 * 数据源处理器配置
 * <p>
 * 因为 DynamicDataSourceAutoConfiguration 被启动类排除（避免与若依 Druid 主库冲突），
 * 需要在此手动注册 @DS 注解的 AOP 切面，否则 @DS 注解将完全无效。
 *
 * @author wangzh
 * @version 2023/8/18
 * @since 2023/8/18
 */
@Configuration
@AutoConfigureBefore(DynamicDataSourceAutoConfiguration.class)
@ConditionalOnProperty(
        prefix = "spring.datasource.dynamic",
        name = {"enabled"},
        havingValue = "true",
        matchIfMissing = false
)
@AllArgsConstructor
public class DsProcessorConfig {

    private final IDataSourceService iDataSourceService;

    @Bean
    public DsProcessor dsProcessor(BeanFactory beanFactory) {
        DsProcessor headerProcessor = new DsJakartaHeaderProcessor();
        DsProcessor sessionProcessor = new DsJakartaSessionProcessor();
        DsDynamicProcessor dsDynamicProcessor = new DsDynamicProcessor(iDataSourceService);
        dsDynamicProcessor.setBeanResolver(new BeanFactoryResolver(beanFactory));
        DsSpelExpressionProcessor spelExpressionProcessor = new DsSpelExpressionProcessor();
        spelExpressionProcessor.setBeanResolver(new BeanFactoryResolver(beanFactory));
        headerProcessor.setNextProcessor(sessionProcessor);
        sessionProcessor.setNextProcessor(dsDynamicProcessor);
        dsDynamicProcessor.setNextProcessor(spelExpressionProcessor);
        return headerProcessor;
    }

    /**
     * 手动注册 @DS 注解的 AOP 切面。
     * DynamicDataSourceAutoConfiguration 被排除后，其内部的 DynamicDataSourceAopConfiguration
     * 也不会自动加载，需要在此手动补充，否则 @DS 注解完全无效。
     */
    @Bean
    public DynamicDataSourceAnnotationAdvisor dynamicDataSourceAnnotationAdvisor(DsProcessor dsProcessor) {
        DynamicDataSourceAnnotationInterceptor interceptor =
                new DynamicDataSourceAnnotationInterceptor(false, dsProcessor);
        return new DynamicDataSourceAnnotationAdvisor(interceptor, DS.class);
    }
}
