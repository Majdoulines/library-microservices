package ma.library.book.exception;

public class BookNotFoundException extends RuntimeException {
    public BookNotFoundException(Long id) {
        super("Livre introuvable : " + id);
    }
}
