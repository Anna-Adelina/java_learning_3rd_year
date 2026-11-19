package com.booktracker.reporting.controller;

import com.booktracker.booktracker.dto.BookDto;
import com.booktracker.booktracker.entity.ReadingStatus;
import com.booktracker.reporting.entity.ReadingReport;
import com.booktracker.reporting.port.BookLookup;
import com.booktracker.reporting.port.ReadingStats;
import com.booktracker.reporting.repository.ReadingReportRepository;
import com.booktracker.reporting.service.ReadingReminderService;
import com.booktracker.reporting.service.ReadingReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import com.booktracker.reporting.entity.BookActivity;
import com.booktracker.reporting.repository.BookActivityRepository;

import java.util.List;
import java.util.Map;

/** Невеликий API, щоб перевірити роботу сервісу без очікування cron. */
@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReadingReportRepository reportRepository;
    private final ReadingReportService reportService;
    private final ReadingReminderService reminderService;
    private final BookActivityRepository activityRepository;
    private final BookLookup bookLookup;
    private final ReadingStats readingStats;

    @GetMapping
    public List<ReadingReport> list() {
        return reportRepository.findAll();
    }

    @GetMapping("/activity")
    public List<BookActivity> activity() {
        return activityRepository.findAllByOrderByIdDesc();
    }

    @PostMapping("/generate")
    public Map<String, Object> generate(@RequestParam(defaultValue = "WEEKLY") String period) {
        return Map.of("period", period, "created", reportService.generate(period, 1));
    }

    @PostMapping("/reminders")
    public Map<String, Integer> reminders() {
        return Map.of("sent", reminderService.sendReminders(7, 100));
    }

    /** Дія 2: книжка за id. Немає книжки = 404, book-service недоступний = 503. */
    @GetMapping("/books/{id}")
    public BookDto book(@PathVariable long id) {
        return bookLookup.findById(id);
    }

    /** Дія 3: скільки книжок мають статус. */
    @GetMapping("/stats/{status}")
    public Map<String, Object> stats(@PathVariable ReadingStatus status) {
        return Map.of("status", status, "count", readingStats.countByStatus(status));
    }
}
