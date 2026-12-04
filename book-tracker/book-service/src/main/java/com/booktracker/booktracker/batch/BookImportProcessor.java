package com.booktracker.booktracker.batch;

import com.booktracker.booktracker.dto.BookDto;
import com.booktracker.booktracker.entity.Author;
import com.booktracker.booktracker.entity.Book;
import com.booktracker.booktracker.entity.ReadingStatus;
import com.booktracker.booktracker.repository.AuthorRepository;
import com.booktracker.booktracker.repository.BookRepository;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.infrastructure.item.ItemProcessor;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class BookImportProcessor implements ItemProcessor<BookCsvRow, Book> {

    private final AuthorRepository authorRepository;
    private final BookRepository bookRepository;
    private final Validator validator;

    @Override
    public Book process(BookCsvRow row) {
        int line = row.getLineNumber();
        BookDto dto = toDto(row);

        // ті самі правила, що й для POST /api/books
        Set<ConstraintViolation<BookDto>> violations = validator.validate(dto);
        if (!violations.isEmpty()) {
            String reason = violations.stream()
                    .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                    .sorted()
                    .collect(Collectors.joining("; "));
            throw new InvalidRowException(line, reason);
        }

        Author author = authorRepository.findById(dto.getAuthorId())
                .orElseThrow(() -> new InvalidRowException(line, "author not found: id=" + dto.getAuthorId()));

        Optional<Book> existing = bookRepository.findFirstByTitleAndAuthorId(dto.getTitle(), dto.getAuthorId());

        if (existing.isEmpty()) {                       // нова книга
            return Book.builder()
                    .title(dto.getTitle())
                    .author(author)
                    .readingStatus(dto.getReadingStatus())
                    .totalPages(dto.getTotalPages())
                    .pagesRead(dto.getPagesRead())
                    .build();
        }

        Book book = existing.get();
        boolean unchanged = book.getReadingStatus() == dto.getReadingStatus()
                && Objects.equals(book.getTotalPages(), dto.getTotalPages())
                && Objects.equals(book.getPagesRead(), dto.getPagesRead());
        if (unchanged) {
            return null;                                // filter: нічого писати
        }

        book.setReadingStatus(dto.getReadingStatus()); // оновлення
        book.setTotalPages(dto.getTotalPages());
        book.setPagesRead(dto.getPagesRead());
        return book;
    }

    private BookDto toDto(BookCsvRow row) {
        int line = row.getLineNumber();
        return BookDto.builder()
                .title(blankToNull(row.getTitle()))
                .authorId(parseLong(row.getAuthorId(), "authorId", line))
                .readingStatus(parseStatus(row.getReadingStatus(), line))
                .totalPages(parseInt(row.getTotalPages(), "totalPages", line))
                .pagesRead(parseInt(row.getPagesRead(), "pagesRead", line))
                .build();
    }

    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }

    private static Long parseLong(String s, String field, int line) {
        String v = blankToNull(s);
        if (v == null) return null;
        try {
            return Long.valueOf(v);
        } catch (NumberFormatException e) {
            throw new InvalidRowException(line, field + " is not a number: '" + v + "'");
        }
    }

    private static Integer parseInt(String s, String field, int line) {
        String v = blankToNull(s);
        if (v == null) return null;
        try {
            return Integer.valueOf(v);
        } catch (NumberFormatException e) {
            throw new InvalidRowException(line, field + " is not a number: '" + v + "'");
        }
    }

    private static ReadingStatus parseStatus(String s, int line) {
        String v = blankToNull(s);
        if (v == null) return null;
        try {
            return ReadingStatus.valueOf(v.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidRowException(line,
                    "readingStatus must be one of " + Arrays.toString(ReadingStatus.values()) + ": '" + v + "'");
        }
    }
}