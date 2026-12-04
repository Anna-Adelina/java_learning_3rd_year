package com.booktracker.booktracker.batch;

import com.booktracker.booktracker.config.SecurityAuditorAware;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ImportIdentityListenerTest {

    private final SecurityAuditorAware auditorAware = new SecurityAuditorAware();

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void duringJob_auditorIsImportJob_afterJob_backToSystem() {
        ImportIdentityListener listener = new ImportIdentityListener();

        listener.beforeJob(null);
        assertEquals("import-job", auditorAware.getCurrentAuditor().orElseThrow());

        listener.afterJob(null);
        assertEquals("system", auditorAware.getCurrentAuditor().orElseThrow());
    }
}