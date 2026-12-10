package ma.library.loan.repository;

import ma.library.loan.model.Loan;
import ma.library.loan.model.LoanStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface LoanRepository extends JpaRepository<Loan, Long> {

    List<Loan> findByUsernameOrderByLoanDateDesc(String username);

    long countByUsernameAndStatus(String username, LoanStatus status);

    boolean existsByUsernameAndBookIdAndStatus(String username, Long bookId, LoanStatus status);

    List<Loan> findByStatusAndDueDateBeforeAndOverdueNotifiedFalse(LoanStatus status, LocalDate date);
}
