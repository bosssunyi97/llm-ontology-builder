package com.cmict.dbapi.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * 通用进度任务线程池
 */
@Configuration
public class TaskProgressExecutorConfig {

    @Bean(name = "taskProgressExecutor")
    public Executor taskProgressExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(50);
        executor.setThreadNamePrefix("task-progress-");
        executor.initialize();
        return executor;
    }
}
