package ma.library.loan.service;

import ma.library.loan.client.BookClient;
import ma.library.loan.dto.BookDto;
import ma.library.loan.event.LoanEvent;
import ma.library.loan.event.LoanEventType;
import ma.library.loan.exception.ForbiddenOperationException;
import ma.library.loan.exception.LoanNotFoundException;
import ma.library.loan.exception.LoanRuleException;
import ma.library.loan.model.Loan;
import ma.library.loan.model.LoanStatus;
import ma.library.loan.repository.LoanRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Service
public class LoanService {

    private static final Logger log = LoggerFactory.getLogger(LoanService.class);

    private final LoanRepository repository;
    private final BookClient bookClient;
    private final ApplicationEventPublisher events;
    private final Clock clock;
    private final int maxActiveLoans;
    private final int loanDurationDays;

    public LoanService(LoanRepository repository, BookClient bookClient, ApplicationEventPublisher events, Clock clock,
                       @Value("${app.loans.max-active-per-user:3}") int maxActiveLoans,
                       @Value("${app.loans.duration-days:14}") int loanDurationDays) {
        this.repository = repository;
        this.bookClient = bookClient;
        this.events = events;
        this.clock = clock;
        this.maxActiveLoans = maxActiveLoans;
        this.loanDurationDays = loanDurationDays;
    }

    /**
     * Emprunt d'un livre :
     * 1. règles métier locales  2. réservation synchrone dans book-service (409 si indisponible)
     * 3. enregistrement         4. événement LOAN_CREATED publié après commit (Kafka)
     */
    @Transactional
    public Loan borrow(Long bookId, String username, String email) {
        if (repository.countByUsernameAndStatus(username, LoanStatus.BORROWED) >= maxActiveLoans) {
            throw new LoanRuleException("Limite de " + maxActiveLoans + " emprunts simultanés atteinte");
        }
        if (repository.existsByUsernameAndBookIdAndStatus(username, bookId, LoanStatus.BORROWED)) {
            throw new LoanRuleException("Vous avez déjà emprunté ce livre");
        }

        BookDto book = bookClient.reserve(bookId);

        try {
            LocalDate today = LocalDate.now(clock);
            Loan loan = repository.saveAndFlush(new Loan(book.id(), book.title(), username, email,
                    today, today.plusDays(loanDurationDays)));
            events.publishEvent(LoanEvent.of(LoanEventType.LOAN_CREATED, loan));
            return loan;
        } catch (RuntimeException ex) {
            log.warn("Échec d'enregistrement de l'emprunt, compensation sur book-service", ex);
            bookClient.release(bookId);
            throw ex;
        }
    }

    @Transactional
    public Loan returnLoan(Long loanId, String username, boolean isAdmin) {
        Loan loan = findById(loanId, username, isAdmin);
        if (loan.getStatus() == LoanStatus.RETURNED) {
            throw new LoanRuleException("Cet emprunt a déjà été rendu");
        }
        loan.markReturned(LocalDate.now(clock));
        events.publishEvent(LoanEvent.of(LoanEventType.LOAN_RETURNED, loan));
        return loan;
    }

    @Transactional(readOnly = true)
    public Loan findById(Long loanId, String username, boolean isAdmin) {
        Loan loan = repository.findById(loanId).orElseThrow(() -> new LoanNotFoundException(loanId));
        if (!isAdmin && !loan.getUsername().equals(username)) {
            throw new ForbiddenOperationException("Cet emprunt ne vous appartient pas");
        }
        return loan;
    }

    @Transactional(readOnly = true)
    public List<Loan> findByUser(String username) {
        return repository.findByUsernameOrderByLoanDateDesc(username);
    }

    @Transactional(readOnly = true)
    public List<Loan> findAll() {
        return repository.findAll();
    }

    /** Détecte les emprunts en retard et publie un rappel LOAN_OVERDUE (une seule fois par emprunt). */
    @Transactional
    public int notifyOverdueLoans() {
        List<Loan> overdue = repository.findByStatusAndDueDateBeforeAndOverdueNotifiedFalse(
                LoanStatus.BORROWED, LocalDate.now(clock));
        overdue.forEach(loan -> {
            loan.markOverdueNotified();
            events.publishEvent(LoanEvent.of(LoanEventType.LOAN_OVERDUE, loan));
        });
        return overdue.size();
    }
}
