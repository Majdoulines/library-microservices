package ma.library.loan.contract;

import ma.library.loan.client.BookClient;
import ma.library.loan.dto.BookDto;
import ma.library.loan.exception.BookNotFoundException;
import ma.library.loan.exception.BookUnavailableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.cloud.contract.stubrunner.junit.StubRunnerExtension;
import org.springframework.cloud.contract.stubrunner.spring.StubRunnerProperties;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Test de contrat côté CONSOMMATEUR.
 *
 * Stub Runner démarre un serveur WireMock alimenté par le jar "book-service-stubs",
 * généré à partir des contrats Groovy de book-service. Si book-service modifie son API
 * sans mettre à jour le contrat, ses propres tests générés échouent ; si le contrat change
 * d'une façon incompatible avec BookClient, c'est ce test qui échoue.
 */
class BookClientContractTest {

    @RegisterExtension
    static StubRunnerExtension stubRunner = new StubRunnerExtension()
            .downloadStub("ma.library", "book-service", "+", "stubs")
            .stubsMode(StubRunnerProperties.StubsMode.CLASSPATH);
    private BookClient bookClient;

    @BeforeEach
    void setUp() {
        String baseUrl = stubRunner.findStubUrl("ma.library", "book-service").toString();
        bookClient = new BookClient(RestClient.builder().baseUrl(baseUrl).build());
    }

    @Test
    void shouldFetchExistingBook() {
        BookDto book = bookClient.getBook(1L);

        assertThat(book.id()).isEqualTo(1L);
        assertThat(book.title()).isEqualTo("Clean Code");
        assertThat(book.availableCopies()).isEqualTo(2);
    }

    @Test
    void shouldMap404ToBookNotFound() {
        assertThatThrownBy(() -> bookClient.getBook(99L))
                .isInstanceOf(BookNotFoundException.class);
    }

    @Test
    void shouldReserveAvailableBook() {
        BookDto book = bookClient.reserve(1L);

        assertThat(book.availableCopies()).isEqualTo(1);
    }

    @Test
    void shouldMap409ToBookUnavailable() {
        assertThatThrownBy(() -> bookClient.reserve(2L))
                .isInstanceOf(BookUnavailableException.class);
    }
}
