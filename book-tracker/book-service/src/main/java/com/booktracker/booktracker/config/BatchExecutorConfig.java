package com.booktracker.booktracker.config;

import org.springframework.boot.batch.autoconfigure.BatchTaskExecutor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.SimpleAsyncTaskExecutor;
import org.springframework.core.task.TaskExecutor;

@Configuration
public class BatchExecutorConfig {

    /** Job виконується в окремому потоці, тож REST-запит одразу отримує 202, а не чекає кінця імпорту. */
    @Bean
    @BatchTaskExecutor
    public TaskExecutor batchTaskExecutor() {
        return new SimpleAsyncTaskExecutor("import-");
    }
}