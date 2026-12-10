package ma.library.book.contract;

import io.restassured.module.webtestclient.RestAssuredWebTestClient;
import ma.library.book.controller.BookController;
import ma.library.book.exception.BookNotFoundException;
import ma.library.book.exception.BookUnavailableException;
import ma.library.book.exception.GlobalExceptionHandler;
import ma.library.book.model.Book;
import ma.library.book.service.BookEventBroadcaster;
import ma.library.book.service.BookService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Classe de base des tests générés par Spring Cloud Contract (côté producteur).
 * Le contrôleur WebFlux est testé de façon isolée avec un service simulé :
 * pas besoin de base de données, d'Eureka ni de RabbitMQ.
 */
public abstract class BookContractBase {

    @BeforeEach
    void setup() {
        BookService service = mock(BookService.class);

        when(service.findById(1L)).thenReturn(Mono.just(
                new Book(1L, "Clean Code", "Robert C. Martin", "9780132350884", "Informatique", 3, 2)));
        when(service.findById(99L)).thenReturn(Mono.error(new BookNotFoundException(99L)));
        when(service.reserve(1L)).thenReturn(Mono.just(
                new Book(1L, "Clean Code", "Robert C. Martin", "9780132350884", "Informatique", 3, 1)));
        when(service.reserve(2L)).thenReturn(Mono.error(new BookUnavailableException(2L)));

        WebTestClient client = WebTestClient
                .bindToController(new BookController(service, new BookEventBroadcaster()))
                .controllerAdvice(new GlobalExceptionHandler())
                .build();
        RestAssuredWebTestClient.webTestClient(client);
    }

    @AfterEach
    void tearDown() {
        RestAssuredWebTestClient.reset();
    }
}
