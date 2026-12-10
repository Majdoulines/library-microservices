package ma.library.loan.messaging;

/** Message RabbitMQ consommé par book-service pour remettre l'exemplaire en stock. */
public record BookReturnedMessage(Long loanId, Long bookId, String username) {
}
