package ma.library.book.service;

import ma.library.book.dto.BookRequest;
import ma.library.book.exception.BookNotFoundException;
import ma.library.book.exception.BookUnavailableException;
import ma.library.book.exception.DuplicateIsbnException;
import ma.library.book.model.Book;
import ma.library.book.repository.BookRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
public class BookService {

    private static final Logger log = LoggerFactory.getLogger(BookService.class);

    private final BookRepository repository;
    private final BookEventBroadcaster broadcaster;

    public BookService(BookRepository repository, BookEventBroadcaster broadcaster) {
        this.repository = repository;
        this.broadcaster = broadcaster;
    }

    public Flux<Book> findAll(String query, Boolean onlyAvailable) {
        Flux<Book> books = (query == null || query.isBlank())
                ? repository.findAll()
                : repository.findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCase(query, query);
        return Boolean.TRUE.equals(onlyAvailable) ? books.filter(Book::isAvailable) : books;
    }

    public Mono<Book> findById(Long id) {
        return repository.findById(id)
                .switchIfEmpty(Mono.error(new BookNotFoundException(id)));
    }

    public Mono<Book> create(BookRequest request) {
        return repository.existsByIsbn(request.isbn())
                .flatMap(exists -> exists
                        ? Mono.<Book>error(new DuplicateIsbnException(request.isbn()))
                        : repository.save(new Book(null, request.title(), request.author(), request.isbn(),
                        request.category(), request.totalCopies(), request.totalCopies())))
                .doOnNext(broadcaster::publish);
    }

    public Mono<Book> update(Long id, BookRequest request) {
        return findById(id)
                .flatMap(book -> {
                    int borrowed = book.getTotalCopies() - book.getAvailableCopies();
                    book.setTitle(request.title());
                    book.setAuthor(request.author());
                    book.setIsbn(request.isbn());
                    book.setCategory(request.category());
                    book.setTotalCopies(request.totalCopies());
                    book.setAvailableCopies(Math.max(0, request.totalCopies() - borrowed));
                    return repository.save(book);
                })
                .doOnNext(broadcaster::publish);
    }

    public Mono<Void> delete(Long id) {
        return findById(id).flatMap(repository::delete);
    }

    /** Réserve un exemplaire (appelé par loan-service lors d'un emprunt). */
    public Mono<Book> reserve(Long id) {
        return findById(id)
                .flatMap(book -> repository.decrementAvailable(id))
                .flatMap(updated -> updated == 0
                        ? Mono.<Book>error(new BookUnavailableException(id))
                        : findById(id))
                .doOnNext(b -> log.info("Exemplaire réservé : livre {} ({} restant(s))", b.getId(), b.getAvailableCopies()))
                .doOnNext(broadcaster::publish);
    }

    /** Libère un exemplaire (retour d'un livre ou compensation). */
    public Mono<Book> release(Long id) {
        return findById(id)
                .flatMap(book -> repository.incrementAvailable(id))
                .then(findById(id))
                .doOnNext(b -> log.info("Exemplaire libéré : livre {} ({} disponible(s))", b.getId(), b.getAvailableCopies()))
                .doOnNext(broadcaster::publish);
    }
}
