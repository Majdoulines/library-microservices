package ma.library.loan.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OverdueLoanScheduler {

    private static final Logger log = LoggerFactory.getLogger(OverdueLoanScheduler.class);

    private final LoanService loanService;

    public OverdueLoanScheduler(LoanService loanService) {
        this.loanService = loanService;
    }

    @Scheduled(cron = "${app.loans.overdue-check-cron:0 0 8 * * *}")
    public void checkOverdueLoans() {
        int count = loanService.notifyOverdueLoans();
        if (count > 0) {
            log.info("{} rappel(s) de retard publié(s)", count);
        }
    }
}
