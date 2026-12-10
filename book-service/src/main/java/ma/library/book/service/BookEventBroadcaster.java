package ma.library.book.service;

import ma.library.book.model.Book;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

/**
 * Diffuse en temps réel les changements de disponibilité (Server-Sent Events).
 * Sink "multicast" : chaque abonné reçoit les événements émis après son abonnement.
 */
@Component
public class BookEventBroadcaster {

    private final Sinks.Many<Book> sink = Sinks.many().multicast().directBestEffort();

    public void publish(Book book) {
        sink.tryEmitNext(book);
    }

    public Flux<Book> stream() {
        return sink.asFlux();
    }
}
