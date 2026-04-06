package com.cmict.dbapi.task;

import com.cmict.dbapi.service.IDataSourceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 数据源清理 定时任务
 *
 * @author wangzh
 * @version 2023/8/25
 * @since 2023/8/25
 */
@Component
public class DataSourceCleanTask {

    @Autowired
    private IDataSourceService iDataSourceService;

    @Scheduled(initialDelay = 10 * 1000, fixedDelay = 10 * 1000)
    public void removeInvalidDs() {
        iDataSourceService.removeInvalidDs();
    }
}
