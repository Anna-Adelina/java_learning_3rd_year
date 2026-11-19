package com.booktracker.booktracker.grpc;

import com.booktracker.booktracker.service.BookService;
import io.grpc.Server;
import io.grpc.ServerBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.SmartLifecycle;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

/** Увесь gRPC-сервер існує лише при app.grpc.server.enabled=true (за замовчуванням вимкнено). */
@Configuration
@ConditionalOnProperty(name = "app.grpc.server.enabled", havingValue = "true")
public class GrpcServerConfig {

    @Bean
    public BookGrpcService bookGrpcService(BookService bookService) {
        return new BookGrpcService(bookService);
    }

    @Bean
    public GrpcServerLifecycle grpcServerLifecycle(BookGrpcService service,
                                                   @Value("${app.grpc.server.port}") int port) {
        return new GrpcServerLifecycle(service, port);
    }

    /** Стартує і зупиняється разом із Spring-контекстом. */
    static class GrpcServerLifecycle implements SmartLifecycle {

        private static final Logger log = LoggerFactory.getLogger(GrpcServerLifecycle.class);

        private final BookGrpcService service;
        private final int port;
        private Server server;

        GrpcServerLifecycle(BookGrpcService service, int port) {
            this.service = service;
            this.port = port;
        }

        @Override
        public void start() {
            try {
                server = ServerBuilder.forPort(port).addService(service).build().start();
                log.info("gRPC server started on port {}", port);
            } catch (IOException e) {
                throw new IllegalStateException("Cannot start gRPC server on port " + port, e);
            }
        }

        @Override
        public void stop() {
            if (server == null) {
                return;
            }
            server.shutdown();
            try {
                if (!server.awaitTermination(5, TimeUnit.SECONDS)) {
                    server.shutdownNow();
                }
            } catch (InterruptedException e) {
                server.shutdownNow();
                Thread.currentThread().interrupt();
            }
            log.info("gRPC server stopped");
        }

        @Override
        public boolean isRunning() {
            return server != null && !server.isShutdown();
        }
    }
}