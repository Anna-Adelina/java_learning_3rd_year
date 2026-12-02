package com.booktracker.booktracker.idempotency;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "idempotency_key")
@Getter
@Setter
@NoArgsConstructor
public class IdempotencyRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String username;

    @Column(name = "idempotency_key", nullable = false)
    private String idempotencyKey;

    /** null = запит із цим ключем ще виконується. */
    @Column(name = "response_status")
    private Integer responseStatus;

    @Column(name = "response_content_type", length = 100)
    private String responseContentType;

    @Column(name = "response_body", length = 8000)
    private String responseBody;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
}