package com.booktracker.booktracker.batch;

import com.booktracker.booktracker.entity.Author;
import com.booktracker.booktracker.entity.Book;
import com.booktracker.booktracker.entity.ReadingStatus;
import com.booktracker.booktracker.repository.AuthorRepository;
import com.booktracker.booktracker.repository.BookRepository;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BookImportProcessorTest {

    private final AuthorRepository authorRepository = mock(AuthorRepository.class);
    private final BookRepository bookRepository = mock(BookRepository.class);
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    // порядок аргументів: authorRepository, bookRepository, validator
    private final BookImportProcessor processor =
            new BookImportProcessor(authorRepository, bookRepository, validator);

    private BookCsvRow row(int line, String title, String authorId, String status, String total, String read) {
        BookCsvRow r = new BookCsvRow();
        r.setLineNumber(line);
        r.setTitle(title);
        r.setAuthorId(authorId);
        r.setReadingStatus(status);
        r.setTotalPages(total);
        r.setPagesRead(read);
        return r;
    }

    private void authorExists() {
        Author author = Author.builder().id(1L).firstName("Frank").lastName("Herbert").build();
        when(authorRepository.findById(1L)).thenReturn(Optional.of(author));
    }

    private Book existingDune(int pagesRead) {
        return Book.builder().title("Dune").readingStatus(ReadingStatus.READING)
                .totalPages(600).pagesRead(pagesRead).build();
    }

    @Test
    void newBook_isCreated() {
        authorExists();
        when(bookRepository.findFirstByTitleAndAuthorId("Dune", 1L)).thenReturn(Optional.empty());

        Book result = processor.process(row(2, "Dune", "1", "READING", "600", "120"));

        assertNotNull(result);
        assertEquals("Dune", result.getTitle());
        assertEquals(120, result.getPagesRead());
    }

    @Test
    void existingUnchangedBook_isFiltered() {
        authorExists();
        when(bookRepository.findFirstByTitleAndAuthorId("Dune", 1L)).thenReturn(Optional.of(existingDune(120)));

        assertNull(processor.process(row(2, "Dune", "1", "READING", "600", "120")));
    }

    @Test
    void existingChangedBook_isUpdated() {
        authorExists();
        Book existing = existingDune(100);
        when(bookRepository.findFirstByTitleAndAuthorId("Dune", 1L)).thenReturn(Optional.of(existing));

        Book result = processor.process(row(2, "Dune", "1", "READING", "600", "250"));

        assertSame(existing, result);
        assertEquals(250, result.getPagesRead());
    }

    @Test
    void blankTitle_isInvalidWithLineNumber() {
        InvalidRowException ex = assertThrows(InvalidRowException.class,
                () -> processor.process(row(3, "", "1", "PLANNED", "100", "0")));
        assertEquals(3, ex.getLineNumber());
    }

    @Test
    void unknownAuthor_isInvalid() {
        // authorRepository.findById(999) за замовчуванням повертає Optional.empty()
        InvalidRowException ex = assertThrows(InvalidRowException.class,
                () -> processor.process(row(5, "Neuromancer", "999", "PLANNED", "250", "0")));
        assertEquals(5, ex.getLineNumber());
    }

    @Test
    void unknownStatus_isInvalid() {
        InvalidRowException ex = assertThrows(InvalidRowException.class,
                () -> processor.process(row(6, "Snow Crash", "1", "SOMETIMES", "400", "10")));
        assertEquals(6, ex.getLineNumber());
    }

    @Test
    void notANumber_isInvalid() {
        InvalidRowException ex = assertThrows(InvalidRowException.class,
                () -> processor.process(row(7, "Hyperion", "1", "READING", "abc", "5")));
        assertEquals(7, ex.getLineNumber());
    }

    @Test
    void pagesReadAboveTotal_isInvalid() {
        authorExists();
        assertThrows(InvalidRowException.class,
                () -> processor.process(row(8, "Over Read", "1", "READING", "100", "500")));
    }
}