package com.booktracker.reporting.exception;

/** book-service недоступний: відмова з'єднання, тайм-аут/deadline, 5xx або будь-який інший збій. */
public class BookServiceUnavailableException extends RuntimeException {

    public BookServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}