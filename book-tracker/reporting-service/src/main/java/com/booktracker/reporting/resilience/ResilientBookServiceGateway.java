package com.booktracker.reporting.resilience;

import com.booktracker.booktracker.dto.BookDto;
import com.booktracker.booktracker.entity.ReadingStatus;
import com.booktracker.reporting.exception.BookServiceCircuitOpenException;
import com.booktracker.reporting.port.BookServiceGateway;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Primary
public class ResilientBookServiceGateway implements BookServiceGateway {

    private static final String BOOK_SERVICE = "bookService";   // ім'я з application.yml

    private final BookServiceGateway delegate;

    public ResilientBookServiceGateway(@Qualifier("bookServiceGateway") BookServiceGateway delegate) {
        this.delegate = delegate;
    }

    @Override
    @Retry(name = BOOK_SERVICE)
    @CircuitBreaker(name = BOOK_SERVICE, fallbackMethod = "findAllFallback")
    public List<BookDto> findAll() {
        return delegate.findAll();
    }

    @Override
    @Retry(name = BOOK_SERVICE)
    @CircuitBreaker(name = BOOK_SERVICE, fallbackMethod = "findByIdFallback")
    public BookDto findById(long id) {
        return delegate.findById(id);
    }

    @Override
    @Retry(name = BOOK_SERVICE)
    @CircuitBreaker(name = BOOK_SERVICE, fallbackMethod = "countByStatusFallback")
    public long countByStatus(ReadingStatus status) {
        return delegate.countByStatus(status);
    }

    // Fallback спрацьовує ЛИШЕ коли вимикач розімкнений (CallNotPermittedException).
    // Решта помилок (Unavailable, NotFound) проходять як є.
    private List<BookDto> findAllFallback(CallNotPermittedException e) {
        throw new BookServiceCircuitOpenException(e);
    }

    private BookDto findByIdFallback(long id, CallNotPermittedException e) {
        throw new BookServiceCircuitOpenException(e);
    }

    private long countByStatusFallback(ReadingStatus status, CallNotPermittedException e) {
        throw new BookServiceCircuitOpenException(e);
    }
}