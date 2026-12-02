package com.booktracker.reporting.controller.advice;

import com.booktracker.reporting.exception.BookNotFoundException;
import com.booktracker.reporting.exception.BookServiceUnavailableException;
import com.booktracker.reporting.exception.BookServiceCircuitOpenException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BookNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNotFound(BookNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body(HttpStatus.NOT_FOUND, ex.getMessage()));
    }

    @ExceptionHandler(BookServiceCircuitOpenException.class)
    public ResponseEntity<Map<String, Object>> handleCircuitOpen(BookServiceCircuitOpenException ex) {
        log.warn("Rejected by circuit breaker: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(body(HttpStatus.SERVICE_UNAVAILABLE,
                        "book-service is temporarily unavailable: the circuit breaker is open "
                                + "after repeated failures, requests are rejected for now. Please try again later"));
    }

    @ExceptionHandler(BookServiceUnavailableException.class)
    public ResponseEntity<Map<String, Object>> handleUnavailable(BookServiceUnavailableException ex) {
        log.warn("book-service unavailable: {}", ex.getMessage(), ex.getCause());
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(body(HttpStatus.SERVICE_UNAVAILABLE, "book-service is temporarily unavailable"));
    }

    private Map<String, Object> body(HttpStatus status, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now());
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("message", message);
        return body;
    }
}