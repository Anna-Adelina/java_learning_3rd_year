package com.booktracker.reporting.client.http;

import com.booktracker.booktracker.dto.BookDto;
import com.booktracker.booktracker.entity.ReadingStatus;
import com.booktracker.reporting.exception.BookNotFoundException;
import com.booktracker.reporting.exception.BookServiceUnavailableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class RestBookServiceClientTest {

    private MockRestServiceServer server;
    private RestBookServiceClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://book-service");
        server = MockRestServiceServer.bindTo(builder).build();
        BookServiceHttpApi api = HttpServiceProxyFactory
                .builderFor(RestClientAdapter.create(builder.build()))
                .build()
                .createClient(BookServiceHttpApi.class);
        client = new RestBookServiceClient(api);
    }

    @Test
    void findById_returnsBook() {
        server.expect(requestTo("http://book-service/api/books/7"))
                .andRespond(withSuccess(
                        "{\"id\":7,\"title\":\"Dune\",\"authorId\":2,\"readingStatus\":\"READING\"}",
                        MediaType.APPLICATION_JSON));

        BookDto book = client.findById(7);

        assertEquals("Dune", book.getTitle());
        server.verify();
    }

    @Test
    void findById_404_becomesBookNotFoundException() {
        server.expect(requestTo("http://book-service/api/books/99"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThrows(BookNotFoundException.class, () -> client.findById(99));
    }

    @Test
    void findAll_5xx_becomesUnavailable() {
        server.expect(requestTo("http://book-service/api/books"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        assertThrows(BookServiceUnavailableException.class, () -> client.findAll());
    }

    @Test
    void findById_otherClientError_becomesUnavailable() {
        server.expect(requestTo("http://book-service/api/books/5"))
                .andRespond(withStatus(HttpStatus.FORBIDDEN));

        assertThrows(BookServiceUnavailableException.class, () -> client.findById(5));
    }

    @Test
    void countByStatus_connectionFailure_becomesUnavailable() {
        server.expect(requestTo("http://book-service/api/books/count?status=READING"))
                .andRespond(request -> {
                    throw new IOException("Connection refused");
                });

        assertThrows(BookServiceUnavailableException.class,
                () -> client.countByStatus(ReadingStatus.READING));
    }

    @Test
    void countByStatus_returnsNumber() {
        server.expect(requestTo("http://book-service/api/books/count?status=FINISHED"))
                .andRespond(withSuccess("3", MediaType.APPLICATION_JSON));

        assertEquals(3L, client.countByStatus(ReadingStatus.FINISHED));
    }
}