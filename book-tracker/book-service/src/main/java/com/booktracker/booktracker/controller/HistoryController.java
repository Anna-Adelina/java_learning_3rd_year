package com.booktracker.booktracker.controller;

import com.booktracker.booktracker.entity.Author;
import com.booktracker.booktracker.entity.Book;
import com.booktracker.booktracker.entity.Genre;
import com.booktracker.booktracker.service.HistoryService;
import com.booktracker.booktracker.service.HistoryService.HistoryEntry;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/history")
@RequiredArgsConstructor
public class HistoryController {

    private final HistoryService historyService;

    @GetMapping("/genres/{id}")
    public List<HistoryEntry> genre(@PathVariable Long id) {
        return historyService.history(Genre.class, id);
    }

    @GetMapping("/books/{id}")
    public List<HistoryEntry> book(@PathVariable Long id) {
        return historyService.history(Book.class, id);
    }

    @GetMapping("/authors/{id}")
    public List<HistoryEntry> author(@PathVariable Long id) {
        return historyService.history(Author.class, id);
    }
}