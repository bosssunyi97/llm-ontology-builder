package com.cmict.dbapi.processor;

import cn.hutool.core.util.StrUtil;
import com.baomidou.dynamic.datasource.processor.DsSpelExpressionProcessor;
import com.cmict.dbapi.model.vo.DataSourceInfo;
import com.cmict.dbapi.service.IDataSourceService;
import lombok.AllArgsConstructor;
import org.aopalliance.intercept.MethodInvocation;

import java.util.List;

/**
 * 数据源动态处理器
 *
 * @author wangzh
 * @version 2023/8/18
 * @since 2023/8/18
 */
@AllArgsConstructor
public class DsDynamicProcessor extends DsSpelExpressionProcessor {

    /**
     * DS注解中spel表达式的前缀，该值可自定义，想要使用该processor，则注解中的前缀就要和该值相同
     */
    private static final String DYNAMIC_PREFIX = "#dynamic";

    private final IDataSourceService iDataSourceService;

    @Override
    public boolean matches(String key) {
        return key.startsWith(DYNAMIC_PREFIX);
    }

    @Override
    public String doDetermineDatasource(MethodInvocation invocation, String key) {
        String name = super.doDetermineDatasource(invocation, key.replace("dynamic.", ""));
        List<String> defaultDsNames = iDataSourceService.getDefaultDsNames();
        if (StrUtil.isNotBlank(name) && !defaultDsNames.contains(name)) {
            List<String> currentDsNames = iDataSourceService.getCurrentDsNames();
            if (!currentDsNames.contains(name)) {
                // 加锁防止重复添加同一个数据源
                synchronized (DYNAMIC_PREFIX) {
                    currentDsNames = iDataSourceService.getCurrentDsNames();
                    if (!currentDsNames.contains(name)) {
                        // 添加该数据源
                        DataSourceInfo dsInfo = iDataSourceService.getDataSourceCache(name);
                        if (dsInfo == null) {
                            throw new RuntimeException("无法加载数据源");
                        } else if (1 == dsInfo.getDisabled()) {
                            throw new RuntimeException("数据源已禁用");
                        }
                        iDataSourceService.addCurrentDs(dsInfo);
                    }
                }
            }
        }
        return name;
    }
}
