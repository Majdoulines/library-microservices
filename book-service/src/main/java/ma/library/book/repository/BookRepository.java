package ma.library.book.repository;

import ma.library.book.model.Book;
import org.springframework.data.r2dbc.repository.Modifying;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface BookRepository extends ReactiveCrudRepository<Book, Long> {

    Flux<Book> findByAvailableCopiesGreaterThan(int copies);

    Flux<Book> findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCase(String title, String author);

    Mono<Boolean> existsByIsbn(String isbn);

    /** Décrément atomique : renvoie 0 si plus aucun exemplaire n'est disponible. */
    @Modifying
    @Query("UPDATE books SET available_copies = available_copies - 1 WHERE id = :id AND available_copies > 0")
    Mono<Integer> decrementAvailable(Long id);

    @Modifying
    @Query("UPDATE books SET available_copies = available_copies + 1 WHERE id = :id AND available_copies < total_copies")
    Mono<Integer> incrementAvailable(Long id);
}
