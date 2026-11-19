package com.booktracker.booktracker.grpc;

import com.booktracker.booktracker.dto.BookDto;
import com.booktracker.booktracker.entity.ReadingStatus;
import com.booktracker.contract.grpc.BookMessage;
import com.booktracker.contract.grpc.ReadingStatusProto;

final class BookProtoMapper {

    private BookProtoMapper() {
    }

    static BookMessage toMessage(BookDto dto) {
        BookMessage.Builder builder = BookMessage.newBuilder()
                .setId(dto.getId())
                .setTitle(dto.getTitle())
                .setAuthorId(dto.getAuthorId())
                .setReadingStatus(toProto(dto.getReadingStatus()));
        if (dto.getTotalPages() != null) {
            builder.setTotalPages(dto.getTotalPages());
        }
        if (dto.getPagesRead() != null) {
            builder.setPagesRead(dto.getPagesRead());
        }
        if (dto.getCreatedAt() != null) {
            builder.setCreatedAt(dto.getCreatedAt().toString());
        }
        if (dto.getCreatedBy() != null) {
            builder.setCreatedBy(dto.getCreatedBy());
        }
        return builder.build();
    }

    static ReadingStatusProto toProto(ReadingStatus status) {
        return switch (status) {
            case PLANNED -> ReadingStatusProto.READING_STATUS_PLANNED;
            case READING -> ReadingStatusProto.READING_STATUS_READING;
            case FINISHED -> ReadingStatusProto.READING_STATUS_FINISHED;
        };
    }

    /** @return null, якщо значення невідоме (UNSPECIFIED / UNRECOGNIZED) */
    static ReadingStatus fromProto(ReadingStatusProto proto) {
        return switch (proto) {
            case READING_STATUS_PLANNED -> ReadingStatus.PLANNED;
            case READING_STATUS_READING -> ReadingStatus.READING;
            case READING_STATUS_FINISHED -> ReadingStatus.FINISHED;
            default -> null;
        };
    }
}