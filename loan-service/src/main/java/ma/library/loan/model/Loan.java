package ma.library.loan.model;

import jakarta.persistence.*;

import java.time.LocalDate;

@Entity
@Table(name = "loans")
public class Loan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long bookId;

    private String bookTitle;

    @Column(nullable = false)
    private String username;

    private String userEmail;

    @Column(nullable = false)
    private LocalDate loanDate;

    @Column(nullable = false)
    private LocalDate dueDate;

    private LocalDate returnDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LoanStatus status;

    private boolean overdueNotified;

    protected Loan() {
    }

    public Loan(Long bookId, String bookTitle, String username, String userEmail, LocalDate loanDate, LocalDate dueDate) {
        this.bookId = bookId;
        this.bookTitle = bookTitle;
        this.username = username;
        this.userEmail = userEmail;
        this.loanDate = loanDate;
        this.dueDate = dueDate;
        this.status = LoanStatus.BORROWED;
    }

    public void markReturned(LocalDate date) {
        this.status = LoanStatus.RETURNED;
        this.returnDate = date;
    }

    public void markOverdueNotified() {
        this.overdueNotified = true;
    }

    public Long getId() { return id; }
    public Long getBookId() { return bookId; }
    public String getBookTitle() { return bookTitle; }
    public String getUsername() { return username; }
    public String getUserEmail() { return userEmail; }
    public LocalDate getLoanDate() { return loanDate; }
    public LocalDate getDueDate() { return dueDate; }
    public LocalDate getReturnDate() { return returnDate; }
    public LoanStatus getStatus() { return status; }
    public boolean isOverdueNotified() { return overdueNotified; }
}
