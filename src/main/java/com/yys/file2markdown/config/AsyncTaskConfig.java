package com.yys.file2markdown.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * 异步任务线程池配置
 */
@Configuration
public class AsyncTaskConfig {

    @Bean("convertExecutor")
    public Executor convertExecutor(AppConfig appConfig) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(appConfig.getAsync().getCorePoolSize());
        executor.setMaxPoolSize(appConfig.getAsync().getMaxPoolSize());
        executor.setQueueCapacity(appConfig.getAsync().getQueueCapacity());
        executor.setThreadNamePrefix("convert-");
        executor.initialize();
        return executor;
    }
}

