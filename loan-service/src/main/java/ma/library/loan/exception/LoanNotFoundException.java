package ma.library.loan.exception;

public class LoanNotFoundException extends RuntimeException {
    public LoanNotFoundException(Long id) {
        super("Emprunt introuvable : " + id);
    }
}
