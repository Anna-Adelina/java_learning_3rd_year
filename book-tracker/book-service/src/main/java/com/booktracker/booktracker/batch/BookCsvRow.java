package com.booktracker.booktracker.batch;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class BookCsvRow {
    private int lineNumber;      // номер рядка у файлі (разом із заголовком)
    private String title;
    private String authorId;
    private String readingStatus;
    private String totalPages;
    private String pagesRead;
}