package com.booktracker.reporting.client.http;

import com.booktracker.booktracker.dto.BookDto;
import com.booktracker.booktracker.entity.ReadingStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

import java.util.List;

/** Декларативний HTTP-клієнт до book-service. Реалізацію генерує Spring. */
@HttpExchange("/api/books")
public interface BookServiceHttpApi {

    @GetExchange
    List<BookDto> findAll();

    @GetExchange("/{id}")
    BookDto findById(@PathVariable long id);

    @GetExchange("/count")
    Long countByStatus(@RequestParam ReadingStatus status);
}