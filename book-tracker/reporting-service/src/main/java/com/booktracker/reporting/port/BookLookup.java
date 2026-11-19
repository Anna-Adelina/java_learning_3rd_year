package com.booktracker.reporting.port;

import com.booktracker.booktracker.dto.BookDto;

/** Порт: знайти одну книжку за id. */
public interface BookLookup {

    /**
     * @throws com.booktracker.reporting.exception.BookNotFoundException         якщо книжки немає
     * @throws com.booktracker.reporting.exception.BookServiceUnavailableException якщо book-service недоступний
     */
    BookDto findById(long id);
}