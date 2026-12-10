package ma.library.loan.event;

import ma.library.loan.model.Loan;

import java.time.Instant;
import java.util.UUID;

/**
 * Événement publié sur le topic Kafka "loan-events".
 * Les dates sont transmises au format ISO-8601 (String) pour rester indépendantes des versions de Jackson.
 */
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

    public static LoanEvent of(LoanEventType type, Loan loan) {
        return new LoanEvent(UUID.randomUUID().toString(), type, loan.getId(), loan.getBookId(),
                loan.getBookTitle(), loan.getUsername(), loan.getUserEmail(),
                String.valueOf(loan.getLoanDate()), String.valueOf(loan.getDueDate()), Instant.now().toString());
    }
}
