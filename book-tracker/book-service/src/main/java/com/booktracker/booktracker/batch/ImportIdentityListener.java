package com.booktracker.booktracker.batch;

import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.listener.JobExecutionListener;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

public class ImportIdentityListener implements JobExecutionListener {

    public static final String IMPORT_USER = "import-job";

    @Override
    public void beforeJob(JobExecution jobExecution) {
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken(IMPORT_USER, "n/a", List.of()));
        SecurityContextHolder.setContext(context);
    }

    @Override
    public void afterJob(JobExecution jobExecution) {
        SecurityContextHolder.clearContext();   // потік може бути використаний повторно
    }
}