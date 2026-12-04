package com.booktracker.booktracker.config;

import com.booktracker.booktracker.entity.AuditRevision;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AuditRevisionListenerTest {

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void noUser_revisionAuthorIsSystem() {
        AuditRevision revision = new AuditRevision();
        new AuditRevisionListener().newRevision(revision);
        assertEquals("system", revision.getUsername());
    }

    @Test
    void authenticatedUser_revisionAuthorIsUsername() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("anna", "n/a", List.of()));
        AuditRevision revision = new AuditRevision();
        new AuditRevisionListener().newRevision(revision);
        assertEquals("anna", revision.getUsername());
    }
}