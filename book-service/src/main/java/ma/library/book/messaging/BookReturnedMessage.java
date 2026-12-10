package ma.library.book.messaging;

/** Message envoyé par loan-service sur RabbitMQ lorsqu'un livre est rendu. */
public record BookReturnedMessage(Long loanId, Long bookId, String username) {
}
