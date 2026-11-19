package com.booktracker.reporting.port;

/** Усі три порти до book-service разом. Реалізують REST- і gRPC-адаптер. */
public interface BookServiceGateway extends BookCatalog, BookLookup, ReadingStats {
}