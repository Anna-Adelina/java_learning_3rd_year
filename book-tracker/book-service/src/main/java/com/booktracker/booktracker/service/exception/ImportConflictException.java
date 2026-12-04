package com.booktracker.booktracker.service.exception;

public class ImportConflictException extends RuntimeException {
    public ImportConflictException(String message) {
        super(message);
    }
}