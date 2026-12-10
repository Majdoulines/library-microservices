package ma.library.loan.exception;

public class BookUnavailableException extends RuntimeException {
    public BookUnavailableException(Long bookId) {
        super("Le livre " + bookId + " n'est pas disponible actuellement");
    }
}
