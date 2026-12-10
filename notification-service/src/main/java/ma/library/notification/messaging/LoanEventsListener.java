package ma.library.notification.messaging;

import ma.library.notification.event.LoanEvent;
import ma.library.notification.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
public class LoanEventsListener {

    private static final Logger log = LoggerFactory.getLogger(LoanEventsListener.class);

    private final NotificationService notificationService;

    public LoanEventsListener(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @KafkaListener(topics = "${app.kafka.loan-events-topic}", groupId = "notification-service")
    public void onLoanEvent(@Payload LoanEvent event,
                            @Header(KafkaHeaders.RECEIVED_PARTITION) int partition) {
        log.info("[Kafka] {} reçu (emprunt {}, utilisateur {}, partition {})",
                event.type(), event.loanId(), event.username(), partition);
        notificationService.handle(event);
    }
}
