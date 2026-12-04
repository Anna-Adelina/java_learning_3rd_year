package com.booktracker.booktracker.repository;

import com.booktracker.booktracker.entity.Book;
import com.booktracker.booktracker.entity.ReadingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface BookRepository extends JpaRepository<Book, Long> {
    long countByReadingStatus(ReadingStatus status);

    Optional<Book> findFirstByTitleAndAuthorId(String title, Long authorId);
}
