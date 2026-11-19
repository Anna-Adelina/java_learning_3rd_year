package com.booktracker.booktracker.controller;

import com.booktracker.booktracker.annotation.CurrentUsername;
import com.booktracker.booktracker.annotation.PostCreated;
import com.booktracker.booktracker.async.BookCreatedNotifier;
import com.booktracker.booktracker.async.BookDetailsService;
import com.booktracker.booktracker.dto.BookBulkRequest;
import com.booktracker.booktracker.dto.BookDetailsDto;
import com.booktracker.booktracker.dto.BookDto;
import com.booktracker.booktracker.service.BookService;
import com.booktracker.booktracker.entity.ReadingStatus;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;


import java.util.List;

@RestController
@RequestMapping("/api/books")
@RequiredArgsConstructor
public class BookController {

    private final BookService bookService;
    private final BookDetailsService bookDetailsService;
    private final BookCreatedNotifier bookCreatedNotifier;

    @GetMapping
    public List<BookDto> findAll() {
        return bookService.findAll();
    }

    @GetMapping("/count")
    public long countByStatus(@RequestParam ReadingStatus status) {
        return bookService.countByStatus(status);
    }

    @GetMapping("/{id}")
    public BookDto findById(@PathVariable Long id) {
        return bookService.findById(id);
    }

    // два повільні виклики йдуть паралельно, відповідь збирається з обох
    @GetMapping("/{id}/details")
    public BookDetailsDto details(@PathVariable Long id) {
        return bookDetailsService.getDetails(id);
    }

    @PostCreated
    public BookDto create(@Valid @RequestBody BookDto dto, @CurrentUsername String username) {
        dto.setCreatedBy(username);
        BookDto created = bookService.create(dto);
        bookCreatedNotifier.notifyBookCreated(username, created.getTitle());   // fire-and-forget
        return created;
    }

    @PostCreated("/bulk")
    public List<BookDto> createAll(@Valid @RequestBody BookBulkRequest request,
                                   @CurrentUsername String username) {
        request.getBooks().forEach(book -> book.setCreatedBy(username));
        return bookService.createAll(request.getBooks());
    }

    @PutMapping("/{id}")
    public BookDto update(@PathVariable Long id, @Valid @RequestBody BookDto dto) {
        return bookService.update(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        bookService.delete(id);
    }
}