package ma.library.loan.exception;

/** Violation d'une règle métier (limite d'emprunts, double emprunt, emprunt déjà rendu...). */
public class LoanRuleException extends RuntimeException {
    public LoanRuleException(String message) {
        super(message);
    }
}
