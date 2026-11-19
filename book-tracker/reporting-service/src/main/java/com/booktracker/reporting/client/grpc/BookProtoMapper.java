package com.booktracker.reporting.client.grpc;

import com.booktracker.booktracker.dto.BookDto;
import com.booktracker.booktracker.entity.ReadingStatus;
import com.booktracker.contract.grpc.BookMessage;
import com.booktracker.contract.grpc.ReadingStatusProto;

import java.time.LocalDateTime;

final class BookProtoMapper {

    private BookProtoMapper() {
    }

    static BookDto toDto(BookMessage m) {
        return BookDto.builder()
                .id(m.getId())
                .title(m.getTitle())
                .authorId(m.getAuthorId())
                .readingStatus(fromProto(m.getReadingStatus()))
                .totalPages(m.hasTotalPages() ? m.getTotalPages() : null)
                .pagesRead(m.hasPagesRead() ? m.getPagesRead() : null)
                .createdAt(m.getCreatedAt().isEmpty() ? null : LocalDateTime.parse(m.getCreatedAt()))
                .createdBy(m.getCreatedBy().isEmpty() ? null : m.getCreatedBy())
                .build();
    }

    static ReadingStatusProto toProto(ReadingStatus status) {
        return switch (status) {
            case PLANNED -> ReadingStatusProto.READING_STATUS_PLANNED;
            case READING -> ReadingStatusProto.READING_STATUS_READING;
            case FINISHED -> ReadingStatusProto.READING_STATUS_FINISHED;
        };
    }

    /** UNSPECIFIED / UNRECOGNIZED дають null. */
    private static ReadingStatus fromProto(ReadingStatusProto proto) {
        return switch (proto) {
            case READING_STATUS_PLANNED -> ReadingStatus.PLANNED;
            case READING_STATUS_READING -> ReadingStatus.READING;
            case READING_STATUS_FINISHED -> ReadingStatus.FINISHED;
            default -> null;
        };
    }
}