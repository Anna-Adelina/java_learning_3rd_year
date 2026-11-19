package com.booktracker.reporting.port;

import com.booktracker.booktracker.entity.ReadingStatus;

/** Порт: скільки книжок має заданий статус читання. */
public interface ReadingStats {

    /** @throws com.booktracker.reporting.exception.BookServiceUnavailableException якщо book-service недоступний */
    long countByStatus(ReadingStatus status);
}