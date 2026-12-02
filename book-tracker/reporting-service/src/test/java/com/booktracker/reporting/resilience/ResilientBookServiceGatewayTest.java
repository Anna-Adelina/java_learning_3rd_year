package com.booktracker.reporting.resilience;

import com.booktracker.booktracker.entity.ReadingStatus;
import com.booktracker.reporting.exception.BookNotFoundException;
import com.booktracker.reporting.exception.BookServiceCircuitOpenException;
import com.booktracker.reporting.exception.BookServiceUnavailableException;
import com.booktracker.reporting.port.BookServiceGateway;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.springboot.circuitbreaker.autoconfigure.CircuitBreakerAutoConfiguration;
import io.github.resilience4j.springboot.retry.autoconfigure.RetryAutoConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@SpringBootTest(classes = ResilientBookServiceGatewayTest.TestConfig.class)
class ResilientBookServiceGatewayTest {

    /** Мінімальний контекст: аспекти Resilience4j + декоратор + заглушка замість справжнього адаптера. */
    @Configuration
    @EnableAspectJAutoProxy
    @Import({RetryAutoConfiguration.class, CircuitBreakerAutoConfiguration.class,
            ResilienceLoggingConfig.class, ResilientBookServiceGateway.class})
    static class TestConfig {
        @Bean("bookServiceGateway")
        BookServiceGateway bookServiceGateway() {
            return mock(BookServiceGateway.class);
        }
    }

    @Autowired
    private BookServiceGateway gateway;            // @Primary = декоратор

    @Autowired
    @Qualifier("bookServiceGateway")
    private BookServiceGateway delegate;           // заглушка

    @Autowired
    private CircuitBreakerRegistry circuitBreakerRegistry;

    @BeforeEach
    void resetState() {
        reset(delegate);
        circuitBreakerRegistry.circuitBreaker("bookService").reset();
    }

    @Test
    void transientFailure_isRetried_thenSucceeds() {
        when(delegate.countByStatus(ReadingStatus.READING))
                .thenThrow(new BookServiceUnavailableException("down", null))
                .thenThrow(new BookServiceUnavailableException("down", null))
                .thenReturn(7L);

        assertThat(gateway.countByStatus(ReadingStatus.READING)).isEqualTo(7L);
        verify(delegate, times(3)).countByStatus(ReadingStatus.READING);
    }

    @Test
    void persistentFailure_exhaustsAttempts_thenThrowsUnavailable() {
        when(delegate.countByStatus(ReadingStatus.READING))
                .thenThrow(new BookServiceUnavailableException("down", null));

        assertThatThrownBy(() -> gateway.countByStatus(ReadingStatus.READING))
                .isInstanceOf(BookServiceUnavailableException.class);
        verify(delegate, times(3)).countByStatus(ReadingStatus.READING);   // max-attempts з YAML
    }

    @Test
    void notFound_isNotRetried_andDoesNotCountAsFailure() {
        when(delegate.findById(99)).thenThrow(new BookNotFoundException(99));

        for (int i = 0; i < 20; i++) {
            assertThatThrownBy(() -> gateway.findById(99)).isInstanceOf(BookNotFoundException.class);
        }

        verify(delegate, times(20)).findById(99);   // 20 запитів = 20 викликів, жодного повтору
        assertThat(circuitBreakerRegistry.circuitBreaker("bookService").getState())
                .isEqualTo(CircuitBreaker.State.CLOSED);
    }

    @Test
    void circuitOpens_afterRepeatedFailures_andRejectsWithoutCallingService() {
        when(delegate.countByStatus(ReadingStatus.READING))
                .thenThrow(new BookServiceUnavailableException("down", null));

        for (int i = 0; i < 3; i++) {
            assertThatThrownBy(() -> gateway.countByStatus(ReadingStatus.READING))
                    .isInstanceOf(RuntimeException.class);
        }
        assertThat(circuitBreakerRegistry.circuitBreaker("bookService").getState())
                .isEqualTo(CircuitBreaker.State.OPEN);

        clearInvocations(delegate);
        assertThatThrownBy(() -> gateway.countByStatus(ReadingStatus.READING))
                .isInstanceOf(BookServiceCircuitOpenException.class);
        verifyNoInteractions(delegate);              // до book-service виклик не дійшов
    }
}