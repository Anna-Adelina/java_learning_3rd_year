package com.booktracker.booktracker.batch;

import com.booktracker.booktracker.service.exception.ImportConflictException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.jdbc.core.JdbcTemplate;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BookImportServiceConflictTest {

    @TempDir
    Path dir;

    /** Заглушка: "у БД знайдено виконання з таким відбитком". */
    @SuppressWarnings("unchecked")
    private JdbcTemplate jdbcReturning(List<Long> ids) {
        return new JdbcTemplate() {
            @Override
            public <T> List<T> queryForList(String sql, Class<T> elementType, Object... args) {
                return (List<T>) ids;
            }
        };
    }

    private BookImportService service(JdbcTemplate jdbc, JobOperator jobOperator, Job job) throws Exception {
        Files.writeString(dir.resolve("books.csv"), "title,authorId,readingStatus,totalPages,pagesRead\n");
        // порядок аргументів: jobOperator, jobRepository, importBooksJob, props, jdbcTemplate
        return new BookImportService(jobOperator, null, job, new CsvImportProperties(3, 5, dir.toString()), jdbc);
    }

    private JobOperator operatorReturning(long executionId, Job job) throws Exception {
        JobOperator jobOperator = mock(JobOperator.class);
        JobExecution execution = mock(JobExecution.class);
        when(execution.getId()).thenReturn(executionId);
        when(jobOperator.start(any(Job.class), any(JobParameters.class))).thenReturn(execution);
        return jobOperator;
    }

    @Test
    void sameContent_isRejectedWithConflict() throws Exception {
        BookImportService service = service(jdbcReturning(List.of(7L)), null, null);

        ImportConflictException ex = assertThrows(ImportConflictException.class,
                () -> service.start("books.csv", false));
        assertTrue(ex.getMessage().contains("execution id=7"));
    }

    @Test
    void noPreviousExecution_launchesJob() throws Exception {
        Job job = mock(Job.class);
        BookImportService service = service(jdbcReturning(Collections.singletonList(null)),
                operatorReturning(42L, job), job);

        assertEquals(42L, service.start("books.csv", false));
    }

    @Test
    void force_skipsDuplicateCheck() throws Exception {
        Job job = mock(Job.class);
        BookImportService service = service(jdbcReturning(List.of(7L)), operatorReturning(43L, job), job);

        assertEquals(43L, service.start("books.csv", true));
    }
}