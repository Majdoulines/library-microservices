package ma.library.book.exception;

public class BookUnavailableException extends RuntimeException {
    public BookUnavailableException(Long id) {
        super("Aucun exemplaire disponible pour le livre " + id);
    }
}
