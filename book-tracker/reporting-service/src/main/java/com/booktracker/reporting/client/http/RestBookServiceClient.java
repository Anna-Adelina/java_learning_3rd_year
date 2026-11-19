package com.booktracker.reporting.client.http;

import com.booktracker.booktracker.dto.BookDto;
import com.booktracker.booktracker.entity.ReadingStatus;
import com.booktracker.reporting.exception.BookNotFoundException;
import com.booktracker.reporting.exception.BookServiceUnavailableException;
import com.booktracker.reporting.port.BookServiceGateway;
import org.springframework.security.oauth2.core.OAuth2AuthorizationException;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.function.Supplier;

public class RestBookServiceClient implements BookServiceGateway {

    private final BookServiceHttpApi api;

    public RestBookServiceClient(BookServiceHttpApi api) {
        this.api = api;
    }

    @Override
    public List<BookDto> findAll() {
        List<BookDto> books = call("findAll", api::findAll);
        return books == null ? List.of() : books;
    }

    @Override
    public BookDto findById(long id) {
        BookDto book = call("findById", () -> {
            try {
                return api.findById(id);
            } catch (HttpClientErrorException.NotFound e) {
                throw new BookNotFoundException(id);   // 404 = "не знайдено"
            }
        });
        if (book == null) {
            throw new BookServiceUnavailableException("book-service (REST) returned an empty body", null);
        }
        return book;
    }

    @Override
    public long countByStatus(ReadingStatus status) {
        Long count = call("countByStatus", () -> api.countByStatus(status));
        if (count == null) {
            throw new BookServiceUnavailableException("book-service (REST) returned an empty body", null);
        }
        return count;
    }

    /**
     * Усе, що не "не знайдено": відмова з'єднання, тайм-аут, 4xx/5xx, збій отримання токена
     * перетворюється на BookServiceUnavailableException. Типи Spring далі не виходять.
     */
    private <T> T call(String operation, Supplier<T> action) {
        try {
            return action.get();
        } catch (RestClientException | OAuth2AuthorizationException e) {
            throw new BookServiceUnavailableException("book-service (REST) call failed: " + operation, e);
        }
    }
}