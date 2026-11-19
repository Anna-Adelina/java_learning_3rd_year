package com.booktracker.reporting.client.grpc;

import com.booktracker.booktracker.dto.BookDto;
import com.booktracker.booktracker.entity.ReadingStatus;
import com.booktracker.contract.grpc.*;
import com.booktracker.reporting.exception.BookNotFoundException;
import com.booktracker.reporting.exception.BookServiceUnavailableException;
import io.grpc.ManagedChannel;
import io.grpc.Server;
import io.grpc.Status;
import io.grpc.inprocess.InProcessChannelBuilder;
import io.grpc.inprocess.InProcessServerBuilder;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GrpcBookServiceClientTest {

    private Server server;
    private ManagedChannel channel;

    @AfterEach
    void tearDown() {
        if (channel != null) channel.shutdownNow();
        if (server != null) server.shutdownNow();
    }

    private GrpcBookServiceClient clientFor(BookQueryServiceGrpc.BookQueryServiceImplBase impl,
                                            Duration deadline) throws IOException {
        String name = InProcessServerBuilder.generateName();
        server = InProcessServerBuilder.forName(name).directExecutor().addService(impl).build().start();
        channel = InProcessChannelBuilder.forName(name).directExecutor().build();
        return new GrpcBookServiceClient(BookQueryServiceGrpc.newBlockingStub(channel), deadline);
    }

    @Test
    void findById_mapsMessageToDto() throws IOException {
        GrpcBookServiceClient client = clientFor(new BookQueryServiceGrpc.BookQueryServiceImplBase() {
            @Override
            public void getBook(GetBookRequest request, StreamObserver<BookMessage> observer) {
                observer.onNext(BookMessage.newBuilder()
                        .setId(request.getId()).setTitle("Dune").setAuthorId(2)
                        .setReadingStatus(ReadingStatusProto.READING_STATUS_READING)
                        .setTotalPages(400)               // pagesRead не задано, тому має бути null
                        .build());
                observer.onCompleted();
            }
        }, Duration.ofSeconds(2));

        BookDto book = client.findById(7);

        assertEquals(7L, book.getId());
        assertEquals("Dune", book.getTitle());
        assertEquals(ReadingStatus.READING, book.getReadingStatus());
        assertEquals(400, book.getTotalPages());
        assertNull(book.getPagesRead());
    }

    @Test
    void findById_notFoundStatus_becomesBookNotFoundException() throws IOException {
        GrpcBookServiceClient client = clientFor(new BookQueryServiceGrpc.BookQueryServiceImplBase() {
            @Override
            public void getBook(GetBookRequest request, StreamObserver<BookMessage> observer) {
                observer.onError(Status.NOT_FOUND.asRuntimeException());
            }
        }, Duration.ofSeconds(2));

        assertThrows(BookNotFoundException.class, () -> client.findById(99));
    }

    @Test
    void findAll_internalError_becomesUnavailable() throws IOException {
        GrpcBookServiceClient client = clientFor(new BookQueryServiceGrpc.BookQueryServiceImplBase() {
            @Override
            public void listBooks(ListBooksRequest request, StreamObserver<ListBooksResponse> observer) {
                observer.onError(Status.INTERNAL.asRuntimeException());
            }
        }, Duration.ofSeconds(2));

        assertThrows(BookServiceUnavailableException.class, client::findAll);
    }

    @Test
    void countByStatus_deadlineExceeded_becomesUnavailable() throws IOException {
        GrpcBookServiceClient client = clientFor(new BookQueryServiceGrpc.BookQueryServiceImplBase() {
            @Override
            public void countByStatus(CountByStatusRequest request, StreamObserver<CountByStatusResponse> observer) {
                // свідомо не відповідаємо: клієнт має впасти на deadline
            }
        }, Duration.ofMillis(200));

        assertThrows(BookServiceUnavailableException.class,
                () -> client.countByStatus(ReadingStatus.READING));
    }

    @Test
    void serverDown_becomesUnavailable() {
        channel = InProcessChannelBuilder.forName("nobody-listens").directExecutor().build();
        GrpcBookServiceClient client = new GrpcBookServiceClient(
                BookQueryServiceGrpc.newBlockingStub(channel), Duration.ofSeconds(1));

        assertThrows(BookServiceUnavailableException.class, client::findAll);
    }

    @Test
    void countByStatus_returnsCount() throws IOException {
        GrpcBookServiceClient client = clientFor(new BookQueryServiceGrpc.BookQueryServiceImplBase() {
            @Override
            public void countByStatus(CountByStatusRequest request, StreamObserver<CountByStatusResponse> observer) {
                observer.onNext(CountByStatusResponse.newBuilder().setCount(3).build());
                observer.onCompleted();
            }
        }, Duration.ofSeconds(2));

        assertEquals(3L, client.countByStatus(ReadingStatus.FINISHED));
    }
}