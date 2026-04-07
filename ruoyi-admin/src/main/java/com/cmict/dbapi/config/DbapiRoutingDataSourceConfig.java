package com.cmict.dbapi.config;

import com.baomidou.dynamic.datasource.DynamicRoutingDataSource;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Collections;

/**
 * 单独声明 dbapi 专用的 DynamicRoutingDataSource，避免与 DsProcessorConfig 产生循环依赖。
 * <p>
 * 不加 @Primary，让若依的 @Primary DynamicDataSource 继续管理系统库。
 * DataSourceServiceImpl / MybatisPlusConfig 通过 @Qualifier("dbapiRoutingDataSource") 精确注入。
 */
@Configuration
@ConditionalOnProperty(
        prefix = "spring.datasource.dynamic",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = false
)
public class DbapiRoutingDataSourceConfig {

    @Bean(name = "dbapiRoutingDataSource")
    public DynamicRoutingDataSource dbapiRoutingDataSource() {
        // 4.3.x 只有有参构造器，传入空 Provider 列表；
        // 数据源在运行时通过 addDataSource() 动态注册
        return new DynamicRoutingDataSource(Collections.emptyList());
    }
}
