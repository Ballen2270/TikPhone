package com.tikphone.integration.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * Integration module configuration: async executor for click event recording.
 */
@Configuration
@EnableAsync
public class IntegrationConfig {

    @Bean
    public Executor integrationAsyncExecutor(IntegrationAsyncProperties properties) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(properties.getCorePoolSize());
        executor.setMaxPoolSize(properties.getMaxPoolSize());
        executor.setQueueCapacity(properties.getQueueCapacity());
        executor.setThreadNamePrefix("tt-integration-");
        // CallerRunsPolicy: when queue is full, the caller thread runs the task
        // This ensures click events are still recorded even under heavy load
        executor.setRejectedExecutionHandler((r, e) -> {
            // Log warning but still execute in caller thread (fallback)
            r.run();
        });
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        executor.initialize();
        return executor;
    }

    @Data
    @Configuration
    @ConfigurationProperties(prefix = "tikphone.integration.async")
    public static class IntegrationAsyncProperties {
        private int corePoolSize = 4;
        private int maxPoolSize = 8;
        private int queueCapacity = 500;
    }
}
