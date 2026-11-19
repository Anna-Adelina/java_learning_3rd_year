package com.booktracker.reporting.port;

import com.booktracker.booktracker.dto.BookDto;

import java.util.List;

/** Порт: отримати всі книжки з book-service. Не знає, чи це HTTP, чи gRPC. */
public interface BookCatalog {

    /** @throws com.booktracker.reporting.exception.BookServiceUnavailableException якщо book-service недоступний */
    List<BookDto> findAll();
}