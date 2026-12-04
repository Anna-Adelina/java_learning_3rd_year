package com.booktracker.booktracker.batch;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.csv-import")
public record CsvImportProperties(int chunkSize, int skipLimit, String directory) {
}