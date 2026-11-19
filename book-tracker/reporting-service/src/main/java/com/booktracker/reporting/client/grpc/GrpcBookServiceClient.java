package com.booktracker.reporting.client.grpc;

import com.booktracker.booktracker.dto.BookDto;
import com.booktracker.booktracker.entity.ReadingStatus;
import com.booktracker.contract.grpc.*;
import com.booktracker.reporting.exception.BookNotFoundException;
import com.booktracker.reporting.exception.BookServiceUnavailableException;
import com.booktracker.reporting.port.BookServiceGateway;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

public class GrpcBookServiceClient implements BookServiceGateway {
    private final BookQueryServiceGrpc.BookQueryServiceBlockingStub stub;
    private final Duration deadline;

    public GrpcBookServiceClient(BookQueryServiceGrpc.BookQueryServiceBlockingStub stub, Duration deadline) {
        this.stub = stub;
        this.deadline = deadline;
    }

    @Override
    public List<BookDto> findAll() {
        try {
            ListBooksResponse response = call("findAll", s -> s.listBooks(ListBooksRequest.getDefaultInstance()));
            return response.getBooksList().stream().map(BookProtoMapper::toDto).toList();
        } catch (NotFoundSignal e) {
            throw new BookServiceUnavailableException("book-service (gRPC) returned NOT_FOUND for findAll", null);
        }
    }

    @Override
    public BookDto findById(long id) {
        try {
            BookMessage message = call("findById",
                    s -> s.getBook(GetBookRequest.newBuilder().setId(id).build()));
            return BookProtoMapper.toDto(message);
        } catch (NotFoundSignal e) {
            throw new BookNotFoundException(id);
        }
    }

    @Override
    public long countByStatus(ReadingStatus status) {
        try {
            CountByStatusResponse response = call("countByStatus", s -> s.countByStatus(
                    CountByStatusRequest.newBuilder().setStatus(BookProtoMapper.toProto(status)).build()));
            return response.getCount();
        } catch (NotFoundSignal e) {
            throw new BookServiceUnavailableException("book-service (gRPC) returned NOT_FOUND for countByStatus", null);
        }
    }

    /**
     * Deadline виставляється на КОЖЕН виклик: він відраховується від моменту створення,
     * тому один раз на весь stub його ставити не можна.
     * NOT_FOUND позначаємо внутрішнім сигналом, усі інші статуси (UNAVAILABLE, DEADLINE_EXCEEDED,
     * INTERNAL тощо) дають BookServiceUnavailableException. StatusRuntimeException назовні не виходить.
     */
    private <T> T call(String operation,
                       Function<BookQueryServiceGrpc.BookQueryServiceBlockingStub, T> action) {
        try {
            return action.apply(stub.withDeadlineAfter(deadline.toMillis(), TimeUnit.MILLISECONDS));
        } catch (StatusRuntimeException e) {
            if (e.getStatus().getCode() == Status.Code.NOT_FOUND) {
                throw new NotFoundSignal();
            }
            throw new BookServiceUnavailableException(
                    "book-service (gRPC) call failed: " + operation + " [" + e.getStatus().getCode() + "]", e);
        }
    }

    /** Внутрішній сигнал: findById перетворює його на BookNotFoundException. */
    private static final class NotFoundSignal extends RuntimeException {
        NotFoundSignal() {
            super(null, null, false, false);
        }
    }
}