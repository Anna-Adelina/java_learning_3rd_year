package com.booktracker.reporting.exception;

/** Вимикач розімкнений: виклик відхилено, до book-service він навіть не дійшов. */
public class BookServiceCircuitOpenException extends RuntimeException {

    public BookServiceCircuitOpenException(Throwable cause) {
        super("book-service circuit breaker is open: calls are rejected without reaching the service", cause);
    }
}