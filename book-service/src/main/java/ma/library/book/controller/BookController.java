package ma.library.book.controller;

import jakarta.validation.Valid;
import ma.library.book.dto.BookRequest;
import ma.library.book.model.Book;
import ma.library.book.service.BookEventBroadcaster;
import ma.library.book.service.BookService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;

@RestController
@RequestMapping("/api/books")
public class BookController {

    private final BookService service;
    private final BookEventBroadcaster broadcaster;

    public BookController(BookService service, BookEventBroadcaster broadcaster) {
        this.service = service;
        this.broadcaster = broadcaster;
    }

    @GetMapping
    public Flux<Book> findAll(@RequestParam(required = false) String q,
                              @RequestParam(required = false) Boolean available) {
        return service.findAll(q, available);
    }

    @GetMapping("/{id}")
    public Mono<Book> findById(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<Book> create(@Valid @RequestBody BookRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public Mono<Book> update(@PathVariable Long id, @Valid @RequestBody BookRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> delete(@PathVariable Long id) {
        return service.delete(id);
    }

    /** Endpoint interne : réserve un exemplaire (409 si indisponible). */
    @PutMapping("/{id}/reserve")
    public Mono<Book> reserve(@PathVariable Long id) {
        return service.reserve(id);
    }

    /** Endpoint interne : libère un exemplaire. */
    @PutMapping("/{id}/release")
    public Mono<Book> release(@PathVariable Long id) {
        return service.release(id);
    }

    /** Flux temps réel (SSE) des changements de disponibilité, avec un heartbeat toutes les 15 s. */
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<Book>> stream() {
        Flux<ServerSentEvent<Book>> updates = broadcaster.stream()
                .map(book -> ServerSentEvent.<Book>builder(book).event("book-update").id(String.valueOf(book.getId())).build());
        Flux<ServerSentEvent<Book>> heartbeat = Flux.interval(Duration.ofSeconds(15))
                .map(i -> ServerSentEvent.<Book>builder().comment("heartbeat").build());
        return Flux.merge(updates, heartbeat);
    }
}
