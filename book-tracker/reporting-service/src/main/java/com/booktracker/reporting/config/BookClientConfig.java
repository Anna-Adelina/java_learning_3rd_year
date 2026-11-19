package com.booktracker.reporting.config;

import com.booktracker.reporting.client.http.BookServiceHttpApi;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProviderBuilder;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.client.OAuth2ClientHttpRequestInterceptor;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

import java.net.http.HttpClient;


/**
 * Налаштування "пропуску для робота": reporting-service сам просить у Keycloak токен
 * (client credentials, без людини) і додає його до кожного запиту в book-service.
 */
@Configuration
public class BookClientConfig {

    /** Id реєстрації з application.yml (spring.security.oauth2.client.registration.book-service). */
    static final String REGISTRATION_ID = "book-service";

    @Bean
    public OAuth2AuthorizedClientManager authorizedClientManager(ClientRegistrationRepository registrations,
                                                                 OAuth2AuthorizedClientService clientService) {
        // Саме "ServiceManager", а не request-based: Quartz-потік не має HTTP-запиту
        AuthorizedClientServiceOAuth2AuthorizedClientManager manager =
                new AuthorizedClientServiceOAuth2AuthorizedClientManager(registrations, clientService);
        manager.setAuthorizedClientProvider(
                OAuth2AuthorizedClientProviderBuilder.builder().clientCredentials().build());
        return manager;
    }

    @Bean
    public RestClient bookRestClient(BookServiceProperties props, OAuth2AuthorizedClientManager manager) {
        OAuth2ClientHttpRequestInterceptor interceptor = new OAuth2ClientHttpRequestInterceptor(manager);
        interceptor.setClientRegistrationIdResolver(request -> REGISTRATION_ID);

        // тайм-аути задаємо явно, з конфігурації, а не покладаємося на значення за замовчуванням
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(props.rest().connectTimeout())
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(props.rest().readTimeout());

        return RestClient.builder()
                .baseUrl(props.rest().url())
                .requestFactory(requestFactory)
                .requestInterceptor(interceptor)
                .build();
    }

    @Bean
    public BookServiceHttpApi bookServiceHttpApi(@Qualifier("bookRestClient") RestClient bookRestClient) {
        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(bookRestClient))
                .build()
                .createClient(BookServiceHttpApi.class);
    }
}
