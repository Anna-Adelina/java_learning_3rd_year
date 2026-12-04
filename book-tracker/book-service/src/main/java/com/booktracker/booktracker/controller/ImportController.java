package com.booktracker.booktracker.controller;

import com.booktracker.booktracker.batch.BookImportService;
import com.booktracker.booktracker.batch.BookImportService.ImportStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/imports")
@RequiredArgsConstructor
public class ImportController {

    private final BookImportService importService;

    @PostMapping("/books")
    public ResponseEntity<Map<String, Object>> start(@RequestParam("file") String file,
                                                     @RequestParam(value = "force", defaultValue = "false") boolean force)
            throws Exception {
        long executionId = importService.start(file, force);
        return ResponseEntity.accepted().body(Map.of("executionId", executionId));   // 202
    }

    @GetMapping("/{executionId}")
    public ImportStatus status(@PathVariable long executionId) {
        return importService.status(executionId);
    }
}