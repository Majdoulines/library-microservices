package ma.library.loan.exception;

public class BookNotFoundException extends RuntimeException {
    public BookNotFoundException(Long bookId) {
        super("Livre introuvable : " + bookId);
    }
}
