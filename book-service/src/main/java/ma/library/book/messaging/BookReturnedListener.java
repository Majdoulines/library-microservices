package ma.library.book.messaging;

import ma.library.book.service.BookService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Consommateur RabbitMQ : remet en stock l'exemplaire rendu.
 * Le thread du listener n'est pas un thread Netty, l'appel bloquant (block) est donc acceptable ici.
 */
@Component
public class BookReturnedListener {

    private static final Logger log = LoggerFactory.getLogger(BookReturnedListener.class);

    private final BookService bookService;

    public BookReturnedListener(BookService bookService) {
        this.bookService = bookService;
    }

    @RabbitListener(queues = "${app.rabbitmq.book-returned-queue}")
    public void onBookReturned(BookReturnedMessage message) {
        log.info("[RabbitMQ] Retour reçu : emprunt {} / livre {} par {}",
                message.loanId(), message.bookId(), message.username());
        bookService.release(message.bookId()).block(Duration.ofSeconds(10));
    }
}
