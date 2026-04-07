package com.cmict.dbapi.config;

import com.baomidou.dynamic.datasource.DynamicRoutingDataSource;
import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.OptimisticLockerInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import com.cmict.dbapi.mapper.CommonMapper;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MybatisPlusConfig {

    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {

        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL)); // 分页
        interceptor.addInnerInterceptor(new OptimisticLockerInnerInterceptor()); // 乐观锁
        return interceptor;
    }

    @Bean(name = "dbapiCommonMapper")
    @ConditionalOnProperty(prefix = "spring.datasource.dynamic", name = "enabled", havingValue = "true")
    public CommonMapper dbapiCommonMapper(
            @Qualifier("dbapiRoutingDataSource") DynamicRoutingDataSource dbapiRoutingDataSource,
            MybatisPlusInterceptor mybatisPlusInterceptor) throws Exception {
        MybatisSqlSessionFactoryBean sessionFactory = new MybatisSqlSessionFactoryBean();
        sessionFactory.setDataSource(dbapiRoutingDataSource);
        sessionFactory.setPlugins(mybatisPlusInterceptor);
        SqlSessionFactory dbapiSqlSessionFactory = sessionFactory.getObject();
        if (dbapiSqlSessionFactory == null) {
            throw new IllegalStateException("创建 dbapi SqlSessionFactory 失败");
        }
        if (!dbapiSqlSessionFactory.getConfiguration().hasMapper(CommonMapper.class)) {
            dbapiSqlSessionFactory.getConfiguration().addMapper(CommonMapper.class);
        }
        return new SqlSessionTemplate(dbapiSqlSessionFactory).getMapper(CommonMapper.class);
    }
}
