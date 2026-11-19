package com.booktracker.reporting.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties("book-service")
public record BookServiceProperties(String client, Rest rest, Grpc grpc) {

    public record Rest(String url, Duration connectTimeout, Duration readTimeout) {
    }

    public record Grpc(String host, int port, Duration deadline) {
    }
}