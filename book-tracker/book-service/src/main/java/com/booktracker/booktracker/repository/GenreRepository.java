package com.booktracker.booktracker.repository;

import com.booktracker.booktracker.entity.Genre;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GenreRepository extends JpaRepository<Genre, Long> {
}