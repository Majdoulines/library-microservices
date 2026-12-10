package ma.library.loan.client;

import ma.library.loan.dto.BookDto;
import ma.library.loan.exception.BookNotFoundException;
import ma.library.loan.exception.BookUnavailableException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Client REST synchrone vers book-service.
 * En production, le RestClient est "load-balanced" (résolution de http://book-service via Eureka).
 * Son comportement est vérifié par le test de contrat BookClientContractTest.
 */
@Component
public class BookClient {

    private final RestClient restClient;

    public BookClient(RestClient bookRestClient) {
        this.restClient = bookRestClient;
    }

    public BookDto getBook(Long id) {
        return restClient.get()
                .uri("/api/books/{id}", id)
                .retrieve()
                .onStatus(s -> s.value() == HttpStatus.NOT_FOUND.value(), (req, res) -> {
                    throw new BookNotFoundException(id);
                })
                .body(BookDto.class);
    }

    public BookDto reserve(Long id) {
        return restClient.put()
                .uri("/api/books/{id}/reserve", id)
                .retrieve()
                .onStatus(s -> s.value() == HttpStatus.NOT_FOUND.value(), (req, res) -> {
                    throw new BookNotFoundException(id);
                })
                .onStatus(s -> s.value() == HttpStatus.CONFLICT.value(), (req, res) -> {
                    throw new BookUnavailableException(id);
                })
                .body(BookDto.class);
    }

    /** Compensation : remet l'exemplaire en stock si l'enregistrement de l'emprunt échoue. */
    public void release(Long id) {
        restClient.put()
                .uri("/api/books/{id}/release", id)
                .retrieve()
                .toBodilessEntity();
    }
}
