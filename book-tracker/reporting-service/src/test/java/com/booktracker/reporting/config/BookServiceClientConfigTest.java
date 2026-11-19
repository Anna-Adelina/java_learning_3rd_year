package com.booktracker.reporting.config;

import com.booktracker.reporting.client.grpc.GrpcBookServiceClient;
import com.booktracker.reporting.client.http.BookServiceHttpApi;
import com.booktracker.reporting.client.http.RestBookServiceClient;
import com.booktracker.reporting.port.BookServiceGateway;
import io.grpc.ManagedChannel;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class BookServiceClientConfigTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(BookServiceClientConfig.class)
            .withBean(BookServiceHttpApi.class, () -> mock(BookServiceHttpApi.class))
            .withPropertyValues(
                    "book-service.rest.url=http://localhost:8080",
                    "book-service.rest.connect-timeout=1s",
                    "book-service.rest.read-timeout=1s",
                    "book-service.grpc.host=localhost",
                    "book-service.grpc.port=9091",
                    "book-service.grpc.deadline=1s");

    @Test
    void http_selectsRestAdapter() {
        runner.withPropertyValues("book-service.client=http").run(ctx -> {
            assertThat(ctx.getBean(BookServiceGateway.class)).isInstanceOf(RestBookServiceClient.class);
            assertThat(ctx).doesNotHaveBean(ManagedChannel.class);
        });
    }

    @Test
    void grpc_selectsGrpcAdapter_andCreatesChannel() {
        runner.withPropertyValues("book-service.client=grpc").run(ctx -> {
            assertThat(ctx.getBean(BookServiceGateway.class)).isInstanceOf(GrpcBookServiceClient.class);
            assertThat(ctx).hasSingleBean(ManagedChannel.class);
        });
    }

    @Test
    void unknownValue_failsStartup() {
        runner.withPropertyValues("book-service.client=soap").run(ctx -> {
            assertThat(ctx).hasFailed();
            assertThat(ctx.getStartupFailure()).rootCause().hasMessageContaining("soap");
        });
    }
}