package com.booktracker.booktracker.grpc;

import com.booktracker.booktracker.entity.ReadingStatus;
import com.booktracker.booktracker.service.BookService;
import com.booktracker.booktracker.service.exception.EntityNotFoundException;
import com.booktracker.contract.grpc.*;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;

public class BookGrpcService extends BookQueryServiceGrpc.BookQueryServiceImplBase {

    private final BookService bookService;

    public BookGrpcService(BookService bookService) {
        this.bookService = bookService;
    }

    @Override
    public void listBooks(ListBooksRequest request, StreamObserver<ListBooksResponse> observer) {
        ListBooksResponse.Builder response = ListBooksResponse.newBuilder();
        bookService.findAll().forEach(b -> response.addBooks(BookProtoMapper.toMessage(b)));
        observer.onNext(response.build());
        observer.onCompleted();
    }

    @Override
    public void getBook(GetBookRequest request, StreamObserver<BookMessage> observer) {
        try {
            observer.onNext(BookProtoMapper.toMessage(bookService.findById(request.getId())));
            observer.onCompleted();
        } catch (EntityNotFoundException e) {
            observer.onError(Status.NOT_FOUND.withDescription(e.getMessage()).asRuntimeException());
        }
    }

    @Override
    public void countByStatus(CountByStatusRequest request, StreamObserver<CountByStatusResponse> observer) {
        ReadingStatus status = BookProtoMapper.fromProto(request.getStatus());
        if (status == null) {
            observer.onError(Status.INVALID_ARGUMENT.withDescription("Unknown reading status").asRuntimeException());
            return;
        }
        observer.onNext(CountByStatusResponse.newBuilder()
                .setCount(bookService.countByStatus(status))
                .build());
        observer.onCompleted();
    }
}