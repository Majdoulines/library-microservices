package ma.library.book.service;

import ma.library.book.exception.BookNotFoundException;
import ma.library.book.exception.BookUnavailableException;
import ma.library.book.model.Book;
import ma.library.book.repository.BookRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.mockito.Mockito.*;

class BookServiceTest {

    private BookRepository repository;
    private BookService service;

    @BeforeEach
    void setUp() {
        repository = mock(BookRepository.class);
        service = new BookService(repository, new BookEventBroadcaster());
    }

    @Test
    void reserve_decrementsAvailableCopies() {
        Book before = new Book(1L, "Clean Code", "R. Martin", "111", "Info", 3, 2);
        Book after = new Book(1L, "Clean Code", "R. Martin", "111", "Info", 3, 1);
        when(repository.findById(1L)).thenReturn(Mono.just(before), Mono.just(after));
        when(repository.decrementAvailable(1L)).thenReturn(Mono.just(1));

        StepVerifier.create(service.reserve(1L))
                .expectNextMatches(b -> b.getAvailableCopies() == 1)
                .verifyComplete();
    }

    @Test
    void reserve_failsWhenNoCopyLeft() {
        when(repository.findById(2L)).thenReturn(Mono.just(new Book(2L, "T", "A", "222", "Info", 1, 0)));
        when(repository.decrementAvailable(2L)).thenReturn(Mono.just(0));

        StepVerifier.create(service.reserve(2L))
                .expectError(BookUnavailableException.class)
                .verify();
    }

    @Test
    void findById_failsWhenUnknown() {
        when(repository.findById(42L)).thenReturn(Mono.empty());

        StepVerifier.create(service.findById(42L))
                .expectError(BookNotFoundException.class)
                .verify();
        verify(repository, never()).decrementAvailable(any());
    }
}
