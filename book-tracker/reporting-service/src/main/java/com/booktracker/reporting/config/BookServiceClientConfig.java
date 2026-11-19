package com.booktracker.reporting.config;

import com.booktracker.contract.grpc.BookQueryServiceGrpc;
import com.booktracker.reporting.client.grpc.GrpcBookServiceClient;
import com.booktracker.reporting.client.http.BookServiceHttpApi;
import com.booktracker.reporting.client.http.RestBookServiceClient;
import com.booktracker.reporting.port.BookServiceGateway;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Єдине місце, де вирішується, яким транспортом ходити в book-service.
 * Невідоме значення book-service.client зупиняє запуск: адаптер не обирається "мовчки".
 */
@Configuration
@EnableConfigurationProperties(BookServiceProperties.class)
public class BookServiceClientConfig {

    /** Канал існує лише коли вибрано gRPC. Закривається разом із контекстом. */
    @Bean(destroyMethod = "shutdown")
    @ConditionalOnProperty(name = "book-service.client", havingValue = "grpc")
    public ManagedChannel bookServiceChannel(BookServiceProperties props) {
        return ManagedChannelBuilder
                .forAddress(props.grpc().host(), props.grpc().port())
                .usePlaintext()
                .build();
    }

    @Bean
    public BookServiceGateway bookServiceGateway(BookServiceProperties props,
                                                 BookServiceHttpApi httpApi,
                                                 ObjectProvider<ManagedChannel> channel) {
        String type = props.client();
        if ("http".equals(type)) {
            return new RestBookServiceClient(httpApi);
        }
        if ("grpc".equals(type)) {
            return new GrpcBookServiceClient(
                    BookQueryServiceGrpc.newBlockingStub(channel.getObject()),
                    props.grpc().deadline());
        }
        throw new IllegalStateException(
                "Unknown book-service.client='" + type + "'. Allowed values: http, grpc");
    }
}