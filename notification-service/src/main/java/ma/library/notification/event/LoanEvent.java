package ma.library.notification.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Copie locale du schéma de l'événement Kafka publié par loan-service (couplage faible). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record LoanEvent(
        String eventId,
        LoanEventType type,
        Long loanId,
        Long bookId,
        String bookTitle,
        String username,
        String userEmail,
        String loanDate,
        String dueDate,
        String occurredAt) {
}
