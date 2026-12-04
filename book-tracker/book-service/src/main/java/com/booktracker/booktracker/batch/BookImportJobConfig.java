package com.booktracker.booktracker.batch;

import com.booktracker.booktracker.entity.Book;
import com.booktracker.booktracker.repository.BookRepository;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.infrastructure.item.ItemWriter;
import org.springframework.batch.infrastructure.item.file.FlatFileItemReader;
import org.springframework.batch.infrastructure.item.file.LineMapper;
import org.springframework.batch.infrastructure.item.file.transform.DelimitedLineTokenizer;
import org.springframework.batch.infrastructure.item.file.transform.FieldSet;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.FileSystemResource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.batch.infrastructure.item.file.FlatFileParseException;

@Configuration
@EnableConfigurationProperties(CsvImportProperties.class)
public class BookImportJobConfig {

    public static final String JOB_NAME = "importBooksJob";

    /** READER. @StepScope: шлях до файлу береться з параметрів кожного окремого запуску. */
    @Bean
    @StepScope
    public FlatFileItemReader<BookCsvRow> bookCsvReader(@Value("#{jobParameters['filePath']}") String filePath) {
        DelimitedLineTokenizer tokenizer = new DelimitedLineTokenizer();   // роздільник - кома
        tokenizer.setNames("title", "authorId", "readingStatus", "totalPages", "pagesRead");

        LineMapper<BookCsvRow> lineMapper = (line, lineNumber) -> {
            FieldSet fs = tokenizer.tokenize(line);
            BookCsvRow row = new BookCsvRow();
            row.setLineNumber(lineNumber);
            row.setTitle(fs.readString("title"));
            row.setAuthorId(fs.readString("authorId"));
            row.setReadingStatus(fs.readString("readingStatus"));
            row.setTotalPages(fs.readString("totalPages"));
            row.setPagesRead(fs.readString("pagesRead"));
            return row;
        };

        FlatFileItemReader<BookCsvRow> reader = new FlatFileItemReader<>(new FileSystemResource(filePath), lineMapper);
        reader.setName("bookCsvReader");
        reader.setLinesToSkip(1);                                           // пропускаємо заголовок
        return reader;
    }

    /** WRITER. */
    @Bean
    public ItemWriter<Book> bookWriter(BookRepository bookRepository) {
        return chunk -> bookRepository.saveAll(chunk.getItems());
    }

    @Bean
    public Step importBooksStep(JobRepository jobRepository,
                                PlatformTransactionManager transactionManager,
                                FlatFileItemReader<BookCsvRow> bookCsvReader,
                                BookImportProcessor processor,
                                ItemWriter<Book> bookWriter,
                                CsvImportProperties props) {
        return new StepBuilder("importBooksStep", jobRepository)
                .<BookCsvRow, Book>chunk(props.chunkSize())
                .transactionManager(transactionManager)
                .reader(bookCsvReader)
                .processor(processor)
                .writer(bookWriter)
                .faultTolerant()
                .skip(InvalidRowException.class, FlatFileParseException.class)   // що можна пропускати
                .skipLimit(props.skipLimit())                                    // скільки максимум (з yml)
                .skipListener(new BookImportSkipListener())                      // логуємо кожен skip
                .build();
    }

    @Bean
    public Job importBooksJob(JobRepository jobRepository, Step importBooksStep) {
        return new JobBuilder(JOB_NAME, jobRepository)
                .start(importBooksStep)
                .listener(new ImportIdentityListener())
                .build();
    }
}