package com.booktracker.booktracker.idempotency;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class IdempotencyService {

    private final IdempotencyRecordRepository repository;
    private final Clock clock;

    /** true = ключ «захопив» саме цей запит; false = такий ключ уже є (інший запит або повтор). */
    public boolean tryClaim(String username, String key) {
        IdempotencyRecord record = new IdempotencyRecord();
        record.setUsername(username);
        record.setIdempotencyKey(key);
        record.setCreatedAt(LocalDateTime.now(clock));
        try {
            repository.saveAndFlush(record);      // коміт одразу: паралельний запит уже побачить рядок
            return true;
        } catch (DataIntegrityViolationException e) {   // спрацював UNIQUE (username, key)
            return false;
        }
    }

    public Optional<IdempotencyRecord> find(String username, String key) {
        return repository.findByUsernameAndIdempotencyKey(username, key);
    }

    @Transactional
    public void complete(String username, String key, int status, String contentType, String body) {
        find(username, key).ifPresent(r -> {
            r.setResponseStatus(status);
            r.setResponseContentType(contentType);
            r.setResponseBody(body);
        });
    }

    /** Для 5xx і збоїв: прибираємо ключ, щоб клієнт міг повторити запит. */
    @Transactional
    public void release(String username, String key) {
        find(username, key).ifPresent(repository::delete);
    }
}