package com.booktracker.reporting.resilience;

import io.github.resilience4j.core.registry.EntryAddedEvent;
import io.github.resilience4j.core.registry.EntryRemovedEvent;
import io.github.resilience4j.core.registry.EntryReplacedEvent;
import io.github.resilience4j.core.registry.RegistryEventConsumer;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ResilienceLoggingConfig {

    private static final Logger log = LoggerFactory.getLogger(ResilienceLoggingConfig.class);

    /** Resilience4j сам підхоплює цей бін і викликає його для кожного нового Retry. */
    @Bean
    public RegistryEventConsumer<Retry> retryEventLogger() {
        return new RegistryEventConsumer<>() {
            @Override
            public void onEntryAddedEvent(EntryAddedEvent<Retry> event) {
                event.getAddedEntry().getEventPublisher()
                        .onRetry(e -> log.warn("Retry '{}': attempt #{} failed with {}, next attempt in {} ms",
                                e.getName(), e.getNumberOfRetryAttempts(),
                                e.getLastThrowable().getClass().getSimpleName(),
                                e.getWaitInterval().toMillis()))
                        .onError(e -> log.error("Retry '{}': giving up after {} attempts, last error {}",
                                e.getName(), e.getNumberOfRetryAttempts(),
                                e.getLastThrowable().getClass().getSimpleName()))
                        .onIgnoredError(e -> log.info("Retry '{}': error {} is not retried",
                                e.getName(), e.getLastThrowable().getClass().getSimpleName()));
            }

            @Override
            public void onEntryRemovedEvent(EntryRemovedEvent<Retry> event) { }

            @Override
            public void onEntryReplacedEvent(EntryReplacedEvent<Retry> event) { }
        };
    }

    @Bean
    public RegistryEventConsumer<CircuitBreaker> circuitBreakerEventLogger() {
        return new RegistryEventConsumer<>() {
            @Override
            public void onEntryAddedEvent(EntryAddedEvent<CircuitBreaker> event) {
                event.getAddedEntry().getEventPublisher()
                        .onStateTransition(e -> log.warn("CircuitBreaker '{}': {} -> {}",
                                e.getCircuitBreakerName(),
                                e.getStateTransition().getFromState(),
                                e.getStateTransition().getToState()))
                        .onCallNotPermitted(e -> log.warn("CircuitBreaker '{}': call rejected (circuit is OPEN)",
                                e.getCircuitBreakerName()));
            }

            @Override
            public void onEntryRemovedEvent(EntryRemovedEvent<CircuitBreaker> event) { }

            @Override
            public void onEntryReplacedEvent(EntryReplacedEvent<CircuitBreaker> event) { }
        };
    }
}