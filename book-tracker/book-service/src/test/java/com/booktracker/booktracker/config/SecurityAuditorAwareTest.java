package com.booktracker.booktracker.config;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SecurityAuditorAwareTest {

    private final SecurityAuditorAware auditorAware = new SecurityAuditorAware();

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void noAuthentication_returnsSystem() {
        SecurityContextHolder.clearContext();
        assertEquals("system", auditorAware.getCurrentAuditor().orElseThrow());
    }

    @Test
    void authenticatedUser_returnsUsername() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("anna", "n/a", List.of()));
        assertEquals("anna", auditorAware.getCurrentAuditor().orElseThrow());
    }
}