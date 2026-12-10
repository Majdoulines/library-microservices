package ma.library.loan.messaging;

import ma.library.loan.event.LoanEvent;
import ma.library.loan.event.LoanEventType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Publie les messages asynchrones UNIQUEMENT après le commit de la transaction JPA :
 * on n'annonce jamais un emprunt qui n'a pas été réellement enregistré.
 *
 *  - Kafka   (topic loan-events)        : flux d'événements métier -> notification-service
 *  - RabbitMQ (exchange library.exchange): commande "remettre en stock" -> book-service
 */
@Component
public class LoanEventsRelay {

    private static final Logger log = LoggerFactory.getLogger(LoanEventsRelay.class);

    private final KafkaTemplate<String, LoanEvent> kafkaTemplate;
    private final RabbitTemplate rabbitTemplate;
    private final String topic;
    private final String exchange;
    private final String bookReturnedRoutingKey;

    public LoanEventsRelay(KafkaTemplate<String, LoanEvent> kafkaTemplate,
                           RabbitTemplate rabbitTemplate,
                           @Value("${app.kafka.loan-events-topic}") String topic,
                           @Value("${app.rabbitmq.exchange}") String exchange,
                           @Value("${app.rabbitmq.book-returned-routing-key}") String bookReturnedRoutingKey) {
        this.kafkaTemplate = kafkaTemplate;
        this.rabbitTemplate = rabbitTemplate;
        this.topic = topic;
        this.exchange = exchange;
        this.bookReturnedRoutingKey = bookReturnedRoutingKey;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void relay(LoanEvent event) {
        // Clé = username : tous les événements d'un même utilisateur restent ordonnés (même partition)
        kafkaTemplate.send(topic, event.username(), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("[Kafka] Échec de publication de {} : {}", event.type(), ex.getMessage());
                    } else {
                        log.info("[Kafka] {} publié (emprunt {}, partition {})", event.type(), event.loanId(),
                                result.getRecordMetadata().partition());
                    }
                });

        if (event.type() == LoanEventType.LOAN_RETURNED) {
            rabbitTemplate.convertAndSend(exchange, bookReturnedRoutingKey,
                    new BookReturnedMessage(event.loanId(), event.bookId(), event.username()));
            log.info("[RabbitMQ] Retour du livre {} envoyé à book-service", event.bookId());
        }
    }
}
