package com.booktracker.reporting.exception;

public class BookNotFoundException extends RuntimeException {

    public BookNotFoundException(long id) {
        super("Book not found: id=" + id);
    }
}