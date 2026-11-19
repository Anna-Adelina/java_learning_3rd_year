package com.booktracker.reporting.controller;

import com.booktracker.booktracker.dto.BookDto;
import com.booktracker.booktracker.entity.ReadingStatus;
import com.booktracker.reporting.controller.advice.GlobalExceptionHandler;
import com.booktracker.reporting.exception.BookNotFoundException;
import com.booktracker.reporting.exception.BookServiceUnavailableException;
import com.booktracker.reporting.port.BookLookup;
import com.booktracker.reporting.port.ReadingStats;
import com.booktracker.reporting.repository.BookActivityRepository;
import com.booktracker.reporting.repository.ReadingReportRepository;
import com.booktracker.reporting.service.ReadingReminderService;
import com.booktracker.reporting.service.ReadingReportService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ReportControllerErrorTest {

    private BookLookup bookLookup;
    private ReadingStats readingStats;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        bookLookup = mock(BookLookup.class);
        readingStats = mock(ReadingStats.class);
        ReportController controller = new ReportController(
                mock(ReadingReportRepository.class), mock(ReadingReportService.class),
                mock(ReadingReminderService.class), mock(BookActivityRepository.class),
                bookLookup, readingStats);
        mvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void notFound_returns404() throws Exception {
        when(bookLookup.findById(99)).thenThrow(new BookNotFoundException(99));

        mvc.perform(get("/api/reports/books/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void unavailable_returns503() throws Exception {
        when(readingStats.countByStatus(ReadingStatus.READING))
                .thenThrow(new BookServiceUnavailableException("down", null));

        mvc.perform(get("/api/reports/stats/READING"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503));
    }

    @Test
    void found_returns200() throws Exception {
        when(bookLookup.findById(7)).thenReturn(
                BookDto.builder().id(7L).title("Dune").authorId(2L)
                        .readingStatus(ReadingStatus.READING).build());

        mvc.perform(get("/api/reports/books/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Dune"));
    }
}