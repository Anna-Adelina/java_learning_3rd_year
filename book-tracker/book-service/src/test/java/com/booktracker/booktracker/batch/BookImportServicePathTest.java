package com.booktracker.booktracker.batch;

import com.booktracker.booktracker.service.exception.EntityNotFoundException;
import com.booktracker.booktracker.service.exception.InvalidFileNameException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertThrows;

class BookImportServicePathTest {

    // порядок аргументів: jobOperator, jobRepository, importBooksJob, props, jdbcTemplate
    private final BookImportService service =
            new BookImportService(null, null, null, new CsvImportProperties(3, 5, "import"), null);

    @ParameterizedTest
    @ValueSource(strings = {
            "../pom.xml",
            "..\\pom.xml",
            "../../book-service/pom.xml",
            "/etc/passwd",
            "C:\\Windows\\win.ini",
            "sub/books.csv",
            "books.txt",
            "books.csv%00.png",
            "..",
            ".hidden.csv",
            ""
    })
    void unsafeNames_areRejected(String name) {
        assertThrows(InvalidFileNameException.class, () -> service.start(name, false));
    }

    @Test
    void safeName_passesValidation_andOnlyFailsBecauseFileIsMissing() {
        assertThrows(EntityNotFoundException.class, () -> service.start("no-such-file.csv", false));
    }
}