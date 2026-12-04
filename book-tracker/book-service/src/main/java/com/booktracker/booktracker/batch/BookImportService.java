package com.booktracker.booktracker.batch;

import com.booktracker.booktracker.service.exception.EntityNotFoundException;
import com.booktracker.booktracker.service.exception.ImportConflictException;
import com.booktracker.booktracker.service.exception.InvalidFileNameException;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class BookImportService {

    /** Пункт 12: дозволені лише прості імена .csv (без шляхів, без "..", без спецсимволів). */
    private static final Pattern SAFE_FILE_NAME = Pattern.compile("^[A-Za-z0-9_][A-Za-z0-9_.-]{0,99}\\.csv$");

    public record ImportStatus(long executionId, String status, String exitCode,
                               long read, long written, long filtered, long skipped,
                               LocalDateTime startTime, LocalDateTime endTime, String failureReason) {
    }

    // Порядок final-полів важливий: Lombok робить з нього конструктор
    // (jobOperator, jobRepository, importBooksJob, props, jdbcTemplate)
    private final JobOperator jobOperator;
    private final JobRepository jobRepository;
    private final Job importBooksJob;
    private final CsvImportProperties props;
    private final JdbcTemplate jdbcTemplate;

    public long start(String fileName, boolean force) throws Exception {
        Path path = resolveSafely(fileName);                       // пункт 12

        String fileHash = sha256(path);
        if (!force) {                                              // пункт 11
            Optional<Long> previous = findPreviousExecution(fileHash);
            if (previous.isPresent()) {
                throw new ImportConflictException("File already imported (same content): " + fileName
                        + ", execution id=" + previous.get() + ". Use force=true to run it again");
            }
        }

        JobParameters params = new JobParametersBuilder()
                .addString("filePath", path.toString())
                .addString("fileHash", fileHash)
                .addString("runId", UUID.randomUUID().toString())  // кожен запуск окремий (рішення про дубль приймаємо самі)
                .toJobParameters();
        return jobOperator.start(importBooksJob, params).getId();  // повертається одразу, job іде в окремому потоці
    }

    public ImportStatus status(long executionId) {
        JobExecution exec = jobRepository.getJobExecution(executionId);
        if (exec == null) {
            throw new EntityNotFoundException("Import execution not found: id=" + executionId);
        }
        long read = 0, written = 0, filtered = 0, skipped = 0;
        for (StepExecution s : exec.getStepExecutions()) {
            read += s.getReadCount();
            written += s.getWriteCount();
            filtered += s.getFilterCount();
            skipped += s.getSkipCount();
        }
        String failureReason = exec.getAllFailureExceptions().stream()
                .map(Throwable::getMessage)
                .findFirst()
                .orElseGet(() -> firstLine(exec.getExitStatus().getExitDescription()));
        return new ImportStatus(exec.getId(), exec.getStatus().name(), exec.getExitStatus().getExitCode(),
                read, written, filtered, skipped, exec.getStartTime(), exec.getEndTime(), failureReason);
    }

    /** Перетворює ім'я з запиту на шлях, гарантовано всередині папки імпорту (пункт 12). */
    private Path resolveSafely(String fileName) throws IOException {
        // шар 1: білий список
        if (fileName == null || !SAFE_FILE_NAME.matcher(fileName).matches()) {
            throw new InvalidFileNameException(
                    "Invalid file name: only letters, digits, '_', '-', '.' and the .csv extension are allowed");
        }
        // шар 2: результат має лишитися всередині папки імпорту
        Path baseDir = Path.of(props.directory()).toAbsolutePath().normalize();
        Path path = baseDir.resolve(fileName).normalize();
        if (!path.startsWith(baseDir)) {
            throw new InvalidFileNameException("File is outside the import directory");
        }
        if (!Files.isRegularFile(path)) {
            throw new EntityNotFoundException("CSV file not found: " + fileName);   // без повного шляху на диску
        }
        // шар 3: символічні посилання
        if (!path.toRealPath().startsWith(baseDir.toRealPath())) {
            throw new InvalidFileNameException("File is outside the import directory");
        }
        return path;
    }

    /** Id останнього виконання з таким самим вмістом файлу, яке завершилось або ще триває. */
    private Optional<Long> findPreviousExecution(String fileHash) {
        List<Long> ids = jdbcTemplate.queryForList("""
                select max(e.job_execution_id)
                from batch_job_execution e
                join batch_job_execution_params p on p.job_execution_id = e.job_execution_id
                where p.parameter_name = 'fileHash'
                  and p.parameter_value = ?
                  and e.status in ('COMPLETED', 'STARTING', 'STARTED')
                """, Long.class, fileHash);
        return ids.stream().filter(Objects::nonNull).findFirst();
    }

    private static String sha256(Path path) throws IOException {
        try (InputStream in = Files.newInputStream(path)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                digest.update(buffer, 0, read);
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String firstLine(String description) {
        if (description == null || description.isBlank()) {
            return null;
        }
        return description.lines().findFirst().orElse(null);
    }
}