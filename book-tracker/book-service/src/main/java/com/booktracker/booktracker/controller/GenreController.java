package com.booktracker.booktracker.controller;

import com.booktracker.booktracker.entity.Genre;
import com.booktracker.booktracker.repository.GenreRepository;
import com.booktracker.booktracker.service.exception.EntityNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/genres")
@RequiredArgsConstructor
public class GenreController {

    public record GenreRequest(@NotBlank String name, String description) {}

    private final GenreRepository genreRepository;

    @GetMapping
    public List<Genre> findAll() {
        return genreRepository.findAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Genre create(@Valid @RequestBody GenreRequest request) {
        return genreRepository.save(Genre.builder()
                .name(request.name())
                .description(request.description())
                .build());
    }

    @PutMapping("/{id}")
    public Genre update(@PathVariable Long id, @Valid @RequestBody GenreRequest request) {
        Genre genre = genreRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Genre not found: id=" + id));
        genre.setName(request.name());
        genre.setDescription(request.description());
        return genreRepository.save(genre);
    }
}