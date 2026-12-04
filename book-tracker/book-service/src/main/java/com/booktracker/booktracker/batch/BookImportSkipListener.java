package com.booktracker.booktracker.batch;

import com.booktracker.booktracker.entity.Book;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.listener.SkipListener;
import org.springframework.batch.infrastructure.item.file.FlatFileParseException;

@Slf4j
public class BookImportSkipListener implements SkipListener<BookCsvRow, Book> {

    /** Рядок не вдалося розібрати (наприклад, не та кількість колонок). */
    @Override
    public void onSkipInRead(Throwable t) {
        if (t instanceof FlatFileParseException e) {
            String reason = e.getCause() != null ? e.getCause().getMessage() : e.getMessage();
            log.warn("Import skip (read): line {} - {} | input: [{}]", e.getLineNumber(), reason, e.getInput());
        } else {
            log.warn("Import skip (read): {}", t.getMessage());
        }
    }

    /** Рядок розібрано, але він порушує правила (processor кинув InvalidRowException). */
    @Override
    public void onSkipInProcess(BookCsvRow row, Throwable t) {
        String reason = t instanceof InvalidRowException e ? e.getReason() : t.getMessage();
        log.warn("Import skip (process): line {} - {}", row.getLineNumber(), reason);
    }
}